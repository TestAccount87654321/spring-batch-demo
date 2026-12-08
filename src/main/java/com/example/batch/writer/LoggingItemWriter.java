package com.example.batch.writer;

import com.example.batch.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.database.JpaItemWriter;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * DECORATOR pattern: wraps the real JPA writer and adds logging
 * around it, without changing the writer itself. The step sees only
 * this ItemWriter; the delegate does the persisting. To add more
 * behaviour (metrics, auditing) you would wrap again, not edit.
 *
 * The delegate is the JpaItemWriter bean defined in BatchConfig.
 */
@Component
public class LoggingItemWriter implements ItemWriter<Order> {

    private static final Logger log = LoggerFactory.getLogger(LoggingItemWriter.class);

    private final JpaItemWriter<Order> delegate;

    public LoggingItemWriter(JpaItemWriter<Order> delegate) {
        this.delegate = delegate;
    }

    @Override
    public void write(Chunk<? extends Order> chunk) throws Exception {
        List<String> orderIds = chunk.getItems().stream()
                .map(Order::getOrderId)
                .toList();
        log.info("Writing chunk of {} orders: {}", chunk.size(), orderIds);
        delegate.write(chunk);
        log.info("Wrote {} orders", chunk.size());
    }
}
