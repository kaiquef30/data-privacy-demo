package com.data_privacy_lineage.kaiquef30.batch;

import com.data_privacy_lineage.kaiquef30.batch.es.ElasticsearchDiscoveryTasklet;
import com.data_privacy_lineage.kaiquef30.batch.jdbc.JdbcDiscoveryTasklet;
import com.data_privacy_lineage.kaiquef30.batch.s3.S3DiscoveryTasklet;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@EnableBatchProcessing
@RequiredArgsConstructor
public class DiscoveryJobConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    @Bean
    public Step jdbcStep(JdbcDiscoveryTasklet tasklet) {
        return new StepBuilder("jdbcDiscovery", jobRepository)
                .tasklet(tasklet, transactionManager).build();
    }

    @Bean
    public Step s3Step(S3DiscoveryTasklet tasklet) {
        return new StepBuilder("s3Discovery", jobRepository)
                .tasklet(tasklet, transactionManager).build();
    }

    @Bean
    public Step esStep(ElasticsearchDiscoveryTasklet tasklet) {
        return new StepBuilder("esDiscovery", jobRepository)
                .tasklet(tasklet, transactionManager).build();
    }

    @Bean
    public Job discoveryJob(Step jdbcStep, Step s3Step, Step esStep) {
        return new JobBuilder("discoveryJob", jobRepository)
                .start(jdbcStep)
                .next(s3Step)
                .next(esStep)
                .build();
    }
}
