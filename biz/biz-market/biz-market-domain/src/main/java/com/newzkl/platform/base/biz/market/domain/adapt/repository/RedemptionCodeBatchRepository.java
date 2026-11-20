package com.newzkl.platform.base.biz.market.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeBatchDTO;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeBatchQuery;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 兑换码批次仓储
 */
public interface RedemptionCodeBatchRepository {

    /**
     * 新增批次
     *
     * @param batch 批次数据
     * @return 批次主键
     */
    Long create(RedemptionCodeBatchDTO batch);

    /**
     * 按当前状态流转批次状态
     *
     * @param id   批次ID
     * @param from 当前状态
     * @param to   目标状态
     * @return 更新行数, 0 表示状态已被其他请求改变
     */
    int updateState(Long id, RedemptionCodeEnum.BatchState from, RedemptionCodeEnum.BatchState to);

    /**
     * 按主键查询
     *
     * @param id 批次ID
     * @return 批次数据, 不存在返回 null
     */
    RedemptionCodeBatchDTO detail(Long id);

    /**
     * 分页查询
     *
     * @param req 查询入参
     * @return 批次分页
     */
    Page<RedemptionCodeBatchDTO> page(RedemptionCodeBatchQuery req);

    /**
     * 查询截止时间已过的活动批次
     *
     * @param now 当前时间
     * @return 批次列表, 无数据返回空集合
     */
    List<RedemptionCodeBatchDTO> listActiveEndedBefore(LocalDateTime now);
}
