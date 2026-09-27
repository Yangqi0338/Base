package com.newzkl.platform.base.biz.ai.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.model.calllog.AiTaskCallLogDTO;
import com.newzkl.platform.base.biz.ai.model.calllog.AiTaskCallLogQuery;

/**
 * AI 调用日志持久化端口
 *
 * <p>追加写入, 不更新不删除; 一行 = 一次模型调用尝试</p>
 */
public interface AiTaskCallLogRepository {

    /**
     * 追加一条调用日志
     *
     * @param log 调用日志
     * @return 日志主键
     */
    Long save(AiTaskCallLogDTO log);

    /**
     * 分页查询调用日志
     *
     * @param query 查询条件
     * @return 日志分页
     */
    Page<AiTaskCallLogDTO> page(AiTaskCallLogQuery query);
}
