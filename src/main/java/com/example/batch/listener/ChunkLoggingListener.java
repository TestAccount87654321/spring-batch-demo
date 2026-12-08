package com.example.batch.listener;

import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.ChunkListener;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.stereotype.Component;

/**
 * OBSERVER / Listener pattern at chunk level: logs when each chunk
 * starts, finishes, or errors, so a stuck or slow chunk is visible
 * in the logs. Registered on the chunk step in BatchConfig.
 * ChunkListener's methods all have defaults, so only the ones
 * needed are overridden.
 */
@Component
@Slf4j
public class ChunkLoggingListener implements ChunkListener {

    @Override
    public void beforeChunk(ChunkContext context) {
        log.info("Chunk starting: step={}",
                context.getStepContext().getStepName());
    }

    @Override
    public void afterChunk(ChunkContext context) {
        log.info("Chunk finished: step={}",
                context.getStepContext().getStepName());
    }

    @Override
    public void afterChunkError(ChunkContext context) {
        log.warn("Chunk error: step={}",
                context.getStepContext().getStepName());
    }
}
