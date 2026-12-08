package com.example.batch.exception;

/**
 * Thrown by the processor for a row that fails validation.
 * It is a RuntimeException on purpose: the step's fault-tolerant
 * config lists it in {@code .skip(InvalidOrderException.class)},
 * so a bad row is skipped (and counted) instead of failing the job.
 */
public class InvalidOrderException extends RuntimeException {

    public InvalidOrderException(String message) {
        super(message);
    }
}
