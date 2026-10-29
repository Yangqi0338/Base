package com.newzkl.platform.base.biz.order.infrastructure.dao.refund;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import com.newzkl.platform.base.biz.order.infrastructure.entity.RefundOperationRecordDO;
import com.newzkl.platform.base.biz.order.model.req.query.RefundOperationRecordQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 售后操作记录表 Mapper 接口
 *
 * @author 开发者名称
 * @since 2026-01-23
 */
@Mapper
public interface RefundOperationRecordDAO extends BaseMapper<RefundOperationRecordDO> {

    /**
     * 构建售后操作记录查询条件
     *
     * <p>条件按 Query 字段非空追加, 全部为空时不附加任何过滤: 分页列表与按售后单查
     * 全部操作记录 (refundId) 均复用本方法。按售后单查询时调用方保证退款单主键非空,
     * 与原无条件 {@code eq(refund_id)} 语义一致。</p>
     *
     * @param query 查询条件
     * @return 查询条件包装, 恒非 null
     */
    default BaseLambdaQueryWrapper<RefundOperationRecordDO> getLw(RefundOperationRecordQuery query) {
        BaseLambdaQueryWrapper<RefundOperationRecordDO> wrapper = new BaseLambdaQueryWrapper<RefundOperationRecordDO>()
                .notEmptyEq(RefundOperationRecordDO::getRefundId, query.getRefundId())
                .notEmptyEq(RefundOperationRecordDO::getOrderId, query.getOrderId())
                .notEmptyEq(RefundOperationRecordDO::getOperatorId, query.getOperatorId())
                .notEmptyEq(RefundOperationRecordDO::getOperatorRoleCode, query.getOperatorRoleCode());
        wrapper.orderBy(query);
        return wrapper;
    }
}
