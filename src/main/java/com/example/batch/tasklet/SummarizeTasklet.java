package com.example.batch.tasklet;

import com.example.batch.model.DailySummary;
import com.example.batch.repository.DailySummaryRepository;
import com.example.batch.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A tasklet step: a single unit of work, not chunk-oriented.
 * Runs after the chunk step and writes the daily summary.
 * It reads all persisted Orders (the chunk step has already
 * committed them, since the tasklet runs in its own transaction),
 * totals them, and upserts one DailySummary row for today — so a
 * re-run on the same day updates the row instead of duplicating it.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SummarizeTasklet implements Tasklet {

    private final OrderRepository orderRepository;
    private final DailySummaryRepository dailySummaryRepository;

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        LocalDate today = LocalDate.now();
        long totalOrders = orderRepository.count();
        BigDecimal totalRevenue = orderRepository.findAll().stream()
                .map(order -> order.getTotalAmount())
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        DailySummary summary = dailySummaryRepository.findBySummaryDate(today)
                .map(existing -> {
                    existing.setTotalOrders(totalOrders);
                    existing.setTotalRevenue(totalRevenue);
                    return existing;
                })
                .orElseGet(() -> DailySummary.builder()
                        .summaryDate(today)
                        .totalOrders(totalOrders)
                        .totalRevenue(totalRevenue)
                        .build());
        dailySummaryRepository.save(summary);

        log.info("Daily summary for {}: {} orders, total revenue {}",
                today, totalOrders, totalRevenue);
        return RepeatStatus.FINISHED;
    }
}
