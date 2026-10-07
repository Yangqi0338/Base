package com.newzkl.platform.base.common.core.mq.domain;

import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageConsumerDTO;

import java.time.LocalDateTime;

/**
 * Persistence port for per-consumer-group message state.
 */
public interface LocalMessageConsumerRepository {

    /**
     * Finds a message state for a consumer group.
     *
     * @param localMessageId local message identifier
     * @param consumerGroup runtime consumer group
     * @return state, or {@code null} when absent
     */
    LocalMessageConsumerDTO get(Long localMessageId, String consumerGroup);

    /**
     * Atomically creates or claims a message state.
     *
     * @param localMessageId local message identifier
     * @param consumerGroup runtime consumer group
     * @param staleBefore threshold for reclaiming PROCESSING state
     * @return whether this caller owns processing
     */
    boolean claim(Long localMessageId, String consumerGroup, LocalDateTime staleBefore);

    /**
     * Marks a processing record as successful.
     *
     * @param id consumer state identifier
     * @return whether the state was updated
     */
    boolean markSuccess(Long id);

    /**
     * Marks a processing record as failed.
     *
     * @param id consumer state identifier
     * @param errorMsg failure description
     * @return whether the state was updated
     */
    boolean markFail(Long id, String errorMsg);
}
