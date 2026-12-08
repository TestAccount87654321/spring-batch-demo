package com.example.batch.listener;

import com.example.batch.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * OBSERVER / Listener pattern: Spring Batch notifies this listener
 * when the job finishes; the listener reacts (logs a summary and
 * checks how many orders were persisted) without the job knowing
 * it exists. Registered on the job in BatchConfig.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JobCompletionListener implements JobExecutionListener {

    private final OrderRepository orderRepository;

    @Override
    public void afterJob(JobExecution jobExecution) {
        String jobName = jobExecution.getJobInstance().getJobName();
        BatchStatus status = jobExecution.getStatus();
        String duration = "unknown";
        if (jobExecution.getStartTime() != null && jobExecution.getEndTime() != null) {
            duration = Duration.between(jobExecution.getStartTime(), jobExecution.getEndTime())
                    .toMillis() + " ms";
        }
        long totalOrders = orderRepository.count();
        log.info("Job '{}' finished with status {}. Started: {}, ended: {}, duration: {}. Orders in DB: {}",
                jobName, status, jobExecution.getStartTime(), jobExecution.getEndTime(),
                duration, totalOrders);
    }
}
