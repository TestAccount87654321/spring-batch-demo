package com.example.batch.model;

/**
 * Lifecycle of a persisted order row.
 * SKIPPED is included for completeness (a row that failed validation
 * and was skipped by the step's skip policy never reaches the DB,
 * so in practice persisted rows are PROCESSED).
 */
public enum OrderStatus {
    PROCESSED,
    SKIPPED
}
