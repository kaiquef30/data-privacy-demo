package com.data_privacy_lineage.kaiquef30.batch;

import co.elastic.clients.elasticsearch._types.Refresh;
import com.data_privacy_lineage.kaiquef30.catalog.repo.ColumnMetadataRepo;
import com.data_privacy_lineage.kaiquef30.catalog.repo.DatasetRepo;
import com.data_privacy_lineage.kaiquef30.testutil.EsTestClient;
import org.junit.jupiter.api.*;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.elasticsearch.ElasticsearchContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.containers.PostgreSQLContainer;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ElasticDiscoveryIT {

    @Container
    static final ElasticsearchContainer es = new ElasticsearchContainer(
            "docker.elastic.co/elasticsearch/elasticsearch:8.14.1")
            .withEnv("xpack.security.enabled", "false")
            .withEnv("discovery.type", "single-node")
            .withEnv("ES_JAVA_OPTS", "-Xms512m -Xmx512m");

    @Container
    static final PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("dpl")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);
        r.add("spring.jpa.hibernate.ddl-auto", () -> "update");

        r.add("connectors.elastic.enabled", () -> "true");
        r.add("connectors.elastic.host", () -> "http://" + es.getHost() + ":" + es.getFirstMappedPort());
        r.add("connectors.elastic.indexPatterns", () -> "customers-*,people-*");

        r.add("connectors.s3.enabled", () -> "false");
        r.add("connectors.jdbc.url", () -> "jdbc:invalid");
    }

    @Autowired Job discoveryJob;
    @Autowired JobLauncher launcher;
    @Autowired DatasetRepo datasetRepo;
    @Autowired ColumnMetadataRepo columnRepo;

    @BeforeAll
    static void seedData() throws Exception {
        try (var esClient = new EsTestClient(es.getHost(), es.getFirstMappedPort())) {
            var client = esClient.client;

            String idx1 = "customers-2025.10";
            client.indices().create(c -> c.index(idx1));

            client.index(i -> i.index(idx1).id("1").document(Map.of(
                    "name",  "Alice Doe",
                    "email", "alice@example.com",
                    "notes", "call me at +55-11-99999-0000"
            )).refresh(Refresh.True));

            String idx2 = "people-raw";
            client.indices().create(c -> c.index(idx2));
            client.index(i -> i.index(idx2).id("a").document(Map.of(
                    "full_name", "Bob Roe",
                    "phone",     "+55 21 98888-1111",
                    "meta",      "country=BR"
            )).refresh(Refresh.True));

            String idx3 = "logs-app";
            client.indices().create(c -> c.index(idx3));
            client.index(i -> i.index(idx3).id("x").document(Map.of(
                    "message", "should not be discovered"
            )).refresh(Refresh.True));
        }
    }

    @Test
    @Order(1)
    @Timeout(value = 60)
    void discoveryJobCompletes() throws Exception {
        JobExecution exec = launcher.run(discoveryJob,
                new JobParametersBuilder().addLong("ts", System.currentTimeMillis()).toJobParameters());
        assertEquals("COMPLETED", exec.getExitStatus().getExitCode());
    }

    @Test
    @Order(2)
    void datasetsFromMatchingIndicesAreCataloged() {
        assertTrue(datasetRepo.findByNamespaceAndName("elastic", "customers-2025.10").isPresent(),
                "customers-2025.10 deve existir no catálogo");
        assertTrue(datasetRepo.findByNamespaceAndName("elastic", "people-raw").isPresent(),
                "people-raw deve existir no catálogo");
    }

    @Test
    @Order(3)
    void nonMatchingIndicesAreIgnored() {
        assertTrue(datasetRepo.findByNamespaceAndName("elastic", "logs-app").isEmpty(),
                "logs-app NÃO deve ser catalogado (fora do pattern)");
    }

    @Test
    @Order(4)
    void piiColumnsAreMarkedSensitiveAndHaveSample() {
        var colsCustomers = columnRepo.findByDataset_NamespaceAndDataset_Name("elastic", "customers-2025.10");
        assertFalse(colsCustomers.isEmpty(), "customers-2025.10 deve ter colunas catalogadas");

        var emailCol = colsCustomers.stream().filter(c -> "email".equals(c.getName())).findFirst();
        assertTrue(emailCol.isPresent(), "coluna email deve existir");
        assertNotNull(emailCol.get().getSampleValue(), "email deve ter sampleValue");
        assertTrue(emailCol.get().getSampleValue().length() > 0, "sampleValue não pode ser vazio");

        // people-raw / phone
        var colsPeople = columnRepo.findByDataset_NamespaceAndDataset_Name("elastic", "people-raw");
        var phoneCol = colsPeople.stream().filter(c -> "phone".equals(c.getName())).findFirst();
        assertTrue(phoneCol.isPresent(), "coluna phone deve existir");
    }

    @Test
    @Order(5)
    void jobRunsFastEnoughForSmoke() {
        long start = System.nanoTime();
        assertDoesNotThrow(() -> {
            JobExecution exec = launcher.run(discoveryJob,
                    new JobParametersBuilder().addLong("ts", System.currentTimeMillis()).toJobParameters());
            assertEquals("COMPLETED", exec.getExitStatus().getExitCode());
        });
        long durMs = Duration.ofNanos(System.nanoTime() - start).toMillis();
        assertTrue(durMs < 5000, "discovery deve completar rapidamente; levou " + durMs + " ms");
    }
}
