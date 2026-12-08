package com.example.batch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Order processing batch application.
 *
 * NOTE: no @EnableBatchProcessing here. Spring Boot 3 auto-configures
 * Spring Batch (JobRepository, JobLauncher, JobExplorer) from the
 * spring-boot-starter-batch dependency. Adding @EnableBatchProcessing
 * would switch off that auto-configuration and is only needed when
 * you want to take full manual control.
 */
@SpringBootApplication
public class BatchApplication {

    public static void main(String[] args) {
        SpringApplication.run(BatchApplication.class, args);
    }
}
