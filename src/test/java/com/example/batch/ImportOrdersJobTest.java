package com.example.batch;

import com.example.batch.model.DailySummary;
import com.example.batch.repository.DailySummaryRepository;
import com.example.batch.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.test.JobLauncherTestUtils;
import org.springframework.batch.test.context.SpringBatchTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end job test with @SpringBatchTest. Launches the real job
 * against the real CSV and asserts the outcome in the DB.
 *
 * The CSV has 15 rows, 2 of which are invalid (ORD-005 quantity 0,
 * ORD-008 negative unitPrice), so 13 orders should be persisted and
 * one DailySummary row written. Expected revenue is the sum of the
 * discounted totals: 2212.94.
 */
@SpringBatchTest
@SpringBootTest
class ImportOrdersJobTest {

    @Autowired
    private JobLauncherTestUtils jobLauncherTestUtils;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private DailySummaryRepository dailySummaryRepository;

    @Test
    void importOrdersJob_processesValidRowsSkipsInvalidAndSummarises() throws Exception {
        JobParameters params = new JobParametersBuilder()
                .addLong("run.id", System.currentTimeMillis())
                .toJobParameters();

        JobExecution execution = jobLauncherTestUtils.launchJob(params);

        assertThat(execution.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(orderRepository.count()).isEqualTo(13);

        List<DailySummary> summaries = dailySummaryRepository.findAll();
        assertThat(summaries).hasSize(1);
        assertThat(summaries.get(0).getTotalOrders()).isEqualTo(13);
        assertThat(summaries.get(0).getTotalRevenue())
                .isEqualByComparingTo(new BigDecimal("2212.94"));

        // A bulk order got its 10% discount: ORD-002 is 12 x 15.00 = 180.00 -> 162.00.
        assertThat(orderRepository.findAll())
                .filteredOn(order -> order.getOrderId().equals("ORD-002"))
                .singleElement()
                .satisfies(order -> {
                    assertThat(order.getTotalAmount()).isEqualByComparingTo(new BigDecimal("162.00"));
                    assertThat(order.getDiscountApplied()).isEqualByComparingTo(new BigDecimal("18.00"));
                });
    }
}
