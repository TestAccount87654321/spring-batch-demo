package com.example.batch.config;

import com.example.batch.dto.OrderInput;
import com.example.batch.exception.InvalidOrderException;
import com.example.batch.listener.ChunkLoggingListener;
import com.example.batch.listener.JobCompletionListener;
import com.example.batch.model.Order;
import com.example.batch.processor.OrderItemProcessor;
import com.example.batch.reader.OrderReaderFactory;
import com.example.batch.tasklet.SummarizeTasklet;
import com.example.batch.writer.LoggingItemWriter;
import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.JpaItemWriter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Job and step assembly.
 *
 * BUILDER pattern: JobBuilder and StepBuilder assemble the job and
 * its steps fluently — the job is {@code readValidateWriteStep}
 * followed by {@code summarizeStep}. Everything is constructor-
 * injected (DEPENDENCY INJECTION); Spring beans are SINGLETONS by
 * default, so there is exactly one of each of these collaborators.
 */
@Configuration
@RequiredArgsConstructor
public class BatchConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final OrderReaderFactory readerFactory;
    private final OrderItemProcessor processor;
    private final LoggingItemWriter loggingWriter;
    private final ChunkLoggingListener chunkListener;
    private final SummarizeTasklet summarizeTasklet;
    private final JobCompletionListener jobListener;

    @Bean
    public Job importOrdersJob() {
        return new JobBuilder("importOrdersJob", jobRepository)
                .listener(jobListener)
                .start(readValidateWriteStep())
                .next(summarizeStep())
                .build();
    }

    /**
     * Chunk-oriented step: read 10 rows at a time, process each one,
     * write the chunk in a single transaction.
     *
     * Fault tolerance: a row that fails validation throws
     * InvalidOrderException and is SKIPPED (up to 5 per job run);
     * a transient DB error (DataAccessException) is RETRIED up to
     * 3 times before the step fails. Skip is for bad data you expect;
     * retry is for transient infrastructure failures.
     */
    @Bean
    public Step readValidateWriteStep() {
        return new StepBuilder("readValidateWriteStep", jobRepository)
                .<OrderInput, Order>chunk(10, transactionManager)
                .reader(readerFactory.createReader(new ClassPathResource("data/orders.csv")))
                .processor(processor)
                .writer(loggingWriter)
                .faultTolerant()
                .skip(InvalidOrderException.class)
                .skipLimit(5)
                .retry(DataAccessException.class)
                .retryLimit(3)
                .listener(chunkListener)
                .build();
    }

    /** Tasklet step: one unit of work — write the daily summary. */
    @Bean
    public Step summarizeStep() {
        return new StepBuilder("summarizeStep", jobRepository)
                .tasklet(summarizeTasklet, transactionManager)
                .build();
    }

    /**
     * The real JPA writer, wrapped by LoggingItemWriter (DECORATOR).
     * It persists each Order with the transaction-bound EntityManager,
     * so the chunk's writes commit or roll back together.
     */
    @Bean
    public JpaItemWriter<Order> orderJpaWriter(EntityManagerFactory entityManagerFactory) {
        JpaItemWriter<Order> writer = new JpaItemWriter<>();
        writer.setEntityManagerFactory(entityManagerFactory);
        return writer;
    }
}
