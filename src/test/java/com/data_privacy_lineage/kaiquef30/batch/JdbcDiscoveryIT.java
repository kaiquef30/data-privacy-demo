package com.data_privacy_lineage.kaiquef30.batch;

import com.data_privacy_lineage.kaiquef30.catalog.repo.ColumnMetadataRepo;
import com.data_privacy_lineage.kaiquef30.catalog.repo.DatasetRepo;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class JdbcDiscoveryIT {

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("dpl")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",      pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);

        r.add("spring.jpa.hibernate.ddl-auto", () -> "none");
        r.add("spring.flyway.enabled",          () -> "true");
        r.add("spring.flyway.locations",        () -> "classpath:db.migration,classpath:db/migration");
        r.add("spring.sql.init.mode",           () -> "never");
        r.add("spring.batch.jdbc.initialize-schema", () -> "never");
        r.add("spring.batch.job.enabled",       () -> "false");
        r.add("logging.level.org.flywaydb",  () -> "DEBUG");

        r.add("connectors.jdbc.url",      pg::getJdbcUrl);
        r.add("connectors.jdbc.username", pg::getUsername);
        r.add("connectors.jdbc.password", pg::getPassword);
        r.add("connectors.jdbc.schemas",  () -> "public");

        r.add("connectors.s3.enabled",      () -> "false");
        r.add("connectors.elastic.enabled", () -> "false");
    }



    @Autowired Job discoveryJob;
    @Autowired JobLauncher launcher;
    @Autowired DatasetRepo datasetRepo;
    @Autowired ColumnMetadataRepo columnRepo;

    @Test
    void discoveryPopulatesCatalog() throws Exception {
        JobExecution exec = launcher.run(discoveryJob,
                new JobParametersBuilder().addLong("ts", System.currentTimeMillis()).toJobParameters());
        assertEquals("COMPLETED", exec.getExitStatus().getExitCode());

        var ds = datasetRepo.findByNamespaceAndName("jdbc", "public.customers");
        assertTrue(ds.isPresent());

        var cols = columnRepo.findByDataset_NamespaceAndDataset_Name("jdbc", "public.customers");
        assertFalse(cols.isEmpty());
        assertTrue(cols.stream().anyMatch(c -> c.getName().equals("email")));
    }
}
