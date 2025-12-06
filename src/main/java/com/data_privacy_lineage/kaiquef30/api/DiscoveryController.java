package com.data_privacy_lineage.kaiquef30.api;

import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/discovery")
@RequiredArgsConstructor
public class DiscoveryController {

    private final Job discoveryJob;
    private final JobLauncher launcher;

    @PostMapping("/run")
    public String run() throws Exception {
        JobExecution exec = launcher.run(discoveryJob,
                new JobParametersBuilder().addLong("ts", System.currentTimeMillis()).toJobParameters());
        return exec.getStatus().toString();
    }
}
