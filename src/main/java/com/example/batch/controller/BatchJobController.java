package com.example.batch.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Triggers the batch job over HTTP.
 *
 * COMMAND pattern: the controller builds a Job (the command) with
 * its JobParameters and hands it to the JobLauncher (the invoker)
 * to execute. The controller never runs batch logic itself.
 *
 * A unique {@code run.id} parameter is added on every launch so the
 * job can be re-run — Spring Batch refuses to re-run the same job
 * instance (same job name + same parameters) once it has completed.
 */
@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
@Slf4j
public class BatchJobController {

    private final JobLauncher jobLauncher;
    private final Job importOrdersJob;

    @PostMapping("/import")
    public ResponseEntity<Map<String, Object>> importOrders() {
        try {
            JobParameters params = new JobParametersBuilder()
                    .addLong("run.id", System.currentTimeMillis())
                    .toJobParameters();
            JobExecution execution = jobLauncher.run(importOrdersJob, params);
            return ResponseEntity.accepted().body(Map.of(
                    "jobExecutionId", execution.getId(),
                    "jobName", "importOrdersJob",
                    "status", execution.getStatus().toString()));
        } catch (Exception e) {
            log.error("Failed to launch importOrdersJob", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to launch job: " + e.getMessage()));
        }
    }
}
