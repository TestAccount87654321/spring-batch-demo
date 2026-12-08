# Order Processing — Spring Batch Interview Prep

A production-style Spring Batch job that imports orders from a CSV, validates and enriches them, persists them, then writes a daily summary. Built as interview preparation: every design pattern interviewers ask about is applied somewhere real in the code, and each one is named in a comment at the point where it appears.

## The job

`importOrdersJob` (defined in `BatchConfig`) has two steps:

1. **`readValidateWriteStep`** — chunk-oriented, chunk size 10. Reads `data/orders.csv` (15 rows), validates each row, applies a discount, writes the orders with JPA. Two rows are deliberately invalid (ORD-005 has quantity 0, ORD-008 has a negative unit price) so the skip policy is exercised: they are skipped, not fatal.
2. **`summarizeStep`** — a tasklet. Totals the persisted orders and upserts one `DailySummary` row for today.

Expected outcome of one run: **13 orders persisted, 2 rows skipped, 1 daily summary** with total revenue **2212.94**.

## How to run

```bash
mvn spring-boot:run
```

The job does **not** run on startup (`spring.batch.job.enabled: false`). Trigger it:

```bash
curl -X POST http://localhost:8081/api/jobs/import
```

Response (202):

```json
{"jobExecutionId": 1, "jobName": "importOrdersJob", "status": "COMPLETED"}
```

Then check the results:

- **Swagger UI** (trigger endpoint docs): http://localhost:8081/swagger-ui.html
- **H2 console**: http://localhost:8081/h2-console — JDBC URL `jdbc:h2:mem:orderbatch`, user `sa`, no password. Try `SELECT * FROM orders;` and `SELECT * FROM daily_summary;`, plus the batch meta-data tables `BATCH_JOB_EXECUTION` and `BATCH_STEP_EXECUTION`.
- **Logs**: chunk start/finish lines from `ChunkLoggingListener`, per-chunk order IDs from `LoggingItemWriter`, and the job summary from `JobCompletionListener`.

Run the tests:

```bash
mvn clean verify
```

## Design patterns in this project

| Pattern | Where it appears |
|---|---|
| **Builder** | `JobBuilder` / `StepBuilder` in `config/BatchConfig.java` assemble the job and steps; Lombok `@Builder` on `Order`, `DailySummary`, `OrderInput` |
| **Factory** | `reader/OrderReaderFactory.java` — the single place that knows how to build an order `FlatFileItemReader` |
| **Strategy** | `processor/DiscountStrategy.java` with `NoDiscountStrategy` and `BulkDiscountStrategy`; `OrderItemProcessor` selects one per order (bulk = 10% off at quantity >= 10) |
| **Template Method** | `processor/ValidatingProcessor.java` — `final process()` fixes the skeleton (validate, then transform); subclasses fill in the two steps |
| **Decorator** | `writer/LoggingItemWriter.java` — wraps the real `JpaItemWriter` and adds logging without changing it |
| **Observer / Listener** | `listener/JobCompletionListener.java` (job lifecycle) and `listener/ChunkLoggingListener.java` (chunk lifecycle) |
| **Singleton** | Every Spring bean (`@Component`, `@Configuration`, `@Bean`) is a singleton by default — one `OrderReaderFactory`, one `OrderItemProcessor`, one of each strategy |
| **Adapter** | The `FieldSetMapper` lambda in `OrderReaderFactory` adapts a flat-file `FieldSet` to `OrderInput`; `JpaItemWriter` adapts JPA to the `ItemWriter` interface |
| **Command** | `controller/BatchJobController.java` builds a Job (the command) and hands it to `JobLauncher` (the invoker) — the controller never runs batch logic |
| **Repository** | `repository/OrderRepository.java` and `repository/DailySummaryRepository.java` — the code talks to these interfaces, never to SQL or the `EntityManager` |
| **Dependency Injection** | Constructor injection everywhere (Lombok `@RequiredArgsConstructor` or an explicit constructor); no field `@Autowired` |

## Interview concepts this project demonstrates

1. **Chunk-oriented processing vs tasklet** — the import step reads/processes/writes in chunks of 10 inside one transaction per chunk; the summary step is a single unit of work (a tasklet), not a chunk.
2. **ItemReader / ItemProcessor / ItemWriter** — the three roles of a chunk step, and why they are separate (each is independently testable and replaceable).
3. **Skip vs retry** — skip is for bad data you expect (`InvalidOrderException`, limit 5); retry is for transient infrastructure failures (`DataAccessException`, limit 3). They are configured separately for a reason.
4. **Fault tolerance** — a bad row does not fail the job; the skip policy, skip limit and skip count are visible in `BATCH_STEP_EXECUTION`.
5. **Job parameters and restartability** — the controller adds a unique `run.id` on every launch because Spring Batch refuses to re-run the same job instance (same name + same parameters) once it has completed; a failed run can be restarted and resumes from the last committed chunk.
6. **Listeners** — job and chunk listeners observe lifecycle events without the job knowing they exist; the completion listener is where you would put notifications or downstream triggers.
7. **Job repository / meta-data tables** — `BATCH_JOB_INSTANCE`, `BATCH_JOB_EXECUTION`, `BATCH_STEP_EXECUTION` record every run; that is how restartability and monitoring work, and it is why `spring.batch.jdbc.initialize-schema: always` is set.
8. **Chunk transaction boundaries** — a whole chunk commits or rolls back together; that is why the chunk size is a tuning knob (bigger = fewer transactions, more work lost on a failure).
9. **Scaling** — notes, not implemented: a multi-threaded step (`.taskExecutor(...)`) for CPU-bound processing, and partitioning (a `Partitioner` + one step per partition) for splitting a large input across workers. Both need a restart-safe reader (e.g. a JDBC cursor reader, not a flat file shared across threads).
10. **Testing with @SpringBatchTest** — `ImportOrdersJobTest` launches the real job with `JobLauncherTestUtils` and asserts on the DB; `OrderItemProcessorTest` unit-tests the processor with Mockito, including verifying which discount strategy was selected.
11. **Triggering jobs via JobLauncher** — jobs are not only for schedulers; the REST endpoint shows the on-demand pattern, with 202 Accepted (the job runs asynchronously) and the execution id returned for tracking.
12. **Money handling** — amounts are `BigDecimal`, never `double`; the discount rounds to 2 decimal places with `HALF_UP`, so no repeating decimal ever reaches the DB.
13. **Why no @EnableBatchProcessing** — Spring Boot 3 auto-configures Batch (JobRepository, JobLauncher, JobExplorer) from the starter; the annotation switches that off and is only for full manual control.
14. **Idempotency / upsert** — `orderId` is unique so a re-run cannot duplicate an order, and the summary tasklet upserts on `summaryDate` so re-running on the same day updates the row instead of inserting a second one.

## Project layout

```
src/main/java/com/example/batch/
  BatchApplication.java          — entry point (no @EnableBatchProcessing)
  model/                         — Order, DailySummary, OrderStatus (JPA entities)
  dto/                           — OrderInput (the CSV record)
  reader/                        — OrderReaderFactory (Factory)
  processor/                     — DiscountStrategy, NoDiscountStrategy,
                                   BulkDiscountStrategy, ValidatingProcessor
                                   (Template Method), OrderItemProcessor
  exception/                     — InvalidOrderException (skipped rows)
  writer/                        — LoggingItemWriter (Decorator over JpaItemWriter)
  listener/                      — JobCompletionListener, ChunkLoggingListener (Observer)
  tasklet/                       — SummarizeTasklet
  repository/                    — OrderRepository, DailySummaryRepository
  config/                        — BatchConfig (Job + Step beans, Builder)
  controller/                    — BatchJobController (POST /api/jobs/import, Command)
src/main/resources/
  application.yml                — port 8081, H2, batch schema init, job.enabled=false
  data/orders.csv                — 15 rows, 2 deliberately invalid
src/test/java/com/example/batch/
  OrderItemProcessorTest.java    — Mockito unit test (strategy selection, validation)
  ImportOrdersJobTest.java       — @SpringBatchTest end-to-end job test
```
