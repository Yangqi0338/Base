package com.newzkl.platform.base.biz.ai.domain.adapt.repository;

import com.newzkl.platform.base.biz.ai.model.metering.AiCallRecord;

/**
 * AI 调用日志仓储（保存每次调用的 token 消耗与结果）
 *
 * @author KC
 */
public interface AiCallLogRepository {

    /**
     * 保存一条调用记录（失败不向上抛异常）
     *
     * @param record 调用记录
     */
    void save(AiCallRecord record);
}