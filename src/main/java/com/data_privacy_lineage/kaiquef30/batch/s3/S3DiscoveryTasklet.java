package com.data_privacy_lineage.kaiquef30.batch.s3;

import com.data_privacy_lineage.kaiquef30.catalog.entity.Dataset;
import com.data_privacy_lineage.kaiquef30.catalog.service.CatalogService;
import com.data_privacy_lineage.kaiquef30.common.util.SamplingUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class S3DiscoveryTasklet implements Tasklet {

    private final CatalogService catalog;

    @Value("${connectors.s3.enabled:false}")
    private boolean enabled;
    @Value("${connectors.s3.bucket:}")
    private String bucket;
    @Value("${connectors.s3.prefix:}")
    private String prefix;
    @Value("${connectors.s3.region:us-east-1}")
    private String region;

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        if (!enabled) return RepeatStatus.FINISHED;

        S3Client s3 = S3Client.builder()
                .credentialsProvider(DefaultCredentialsProvider.create())
                .region(Region.of(region)).build();

        var list = s3.listObjectsV2(b -> b.bucket(bucket).prefix(prefix));
        list.contents().forEach(obj -> {
            String key = obj.key();
            Dataset ds = catalog.upsertDataset("s3", key, "s3://" + bucket + "/" + key, "s3", "object");
            try {
                var rsp = s3.getObject(b -> b.bucket(bucket).key(key));
                byte[] buf = rsp.readNBytes(2048);
                String text = new String(buf, StandardCharsets.UTF_8);
                Set<String> tags = SamplingUtil.classify(text);
                catalog.upsertColumn(ds, "content", "text",
                        !tags.isEmpty(), tags.toArray(String[]::new),
                        text.substring(0, Math.min(64, text.length())));
            } catch (Exception ignored) {}
        });

        return RepeatStatus.FINISHED;
    }
}
