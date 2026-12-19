package com.newzkl.platform.base.biz.finance.infrastructure.dao;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.PaymentDO;
import com.newzkl.platform.base.biz.finance.model.pay.req.PaymentQuery;
import org.apache.ibatis.annotations.Mapper;

/**
 * PaymentDAO继承基类
 */
@Mapper
public interface PaymentDAO extends BaseMapper<PaymentDO> {

    /**
     * 构建支付单查询条件
     *
     * <p>合并原 {@code getLwOrderByIdDesc} / {@code getLwByTradeNo} /
     * {@code getLwByTradeNoIfPresent} / {@code getLwByTradeNoAndPayState} /
     * {@code getLwByOrderNo}: 单交易单号写入 tradeNoList (单元素退化为等值)、支付状态写入 payState、
     * 单订单号写入 exactOrderNo、固定排序由 orderByIdDesc 控制; 各字段为空时不追加条件。</p>
     *
     * @param query 查询条件
     * @return 查询条件包装, 恒非 null
     */
    default BaseLambdaQueryWrapper<PaymentDO> getLw(PaymentQuery query) {
        BaseLambdaQueryWrapper<PaymentDO> wrapper = new BaseLambdaQueryWrapper<>(PaymentDO.class);
        wrapper.jsonEq(PaymentDO::getOrderInfo, "level", false, query.getLevel());
        wrapper.notEmptyEq(PaymentDO::getIdentity, query.getIdentity());
        wrapper.notEmptyEq(PaymentDO::getAccountId, query.getAccountId());
        wrapper.notEmptyEq(PaymentDO::getPayState, query.getPayState());
        wrapper.notEmptyIn(PaymentDO::getTradeNo, query.getTradeNoList());
        wrapper.notEmptyIn(PaymentDO::getOrderNo, query.getOrderNoList());
        wrapper.notEmptyEq(PaymentDO::getConsumeType, query.getConsumeType());
        wrapper.notEmptyEq(PaymentDO::getOrderNo, query.getExactOrderNo());
        wrapper.ge(query.getPayTimeStart() != null, PaymentDO::getPayTime, query.getPayTimeStart());
        wrapper.le(query.getPayTimeEnd() != null, PaymentDO::getPayTime, query.getPayTimeEnd());
wrapper.orderBy(query);
        return wrapper;
    }

}
