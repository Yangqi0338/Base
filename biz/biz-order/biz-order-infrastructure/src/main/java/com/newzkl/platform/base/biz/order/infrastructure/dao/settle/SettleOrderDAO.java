package com.newzkl.platform.base.biz.order.infrastructure.dao.settle;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.order.infrastructure.entity.SettleOrderDO;
import com.newzkl.platform.base.biz.order.model.req.query.SettleOrderQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 待结算订单 DAO (settle_order)
 *
 * @author KC
 */
@Mapper
public interface SettleOrderDAO extends BaseMapper<SettleOrderDO> {

    /**
     * 构建待结算订单查询条件
     *
     * @param query 查询条件
     * @return 查询包装器
     */
    default BaseLambdaQueryWrapper<SettleOrderDO> getLw(SettleOrderQuery query) {
        return new BaseLambdaQueryWrapper<SettleOrderDO>()
                .notNullEq(SettleOrderDO::getSupplierId, query.getSupplierId())
                .notEmptyEq(SettleOrderDO::getOrderNo, query.getOrderNo())
                .notNullEq(SettleOrderDO::getSettleDate, query.getSettleDate())
                .notNullEq(SettleOrderDO::getSettleScene, query.getSettleScene())
                .notNullEq(SettleOrderDO::getSettleState, query.getSettleState())
                .notEmptyIn(SettleOrderDO::getSettleState, query.getSettleStateList())
                .notNullEq(SettleOrderDO::getReverseRef, query.getReverseRef());
    }

    /**
     * 构建按订单 + 场景 + 反向键的查询条件 (幂等 upsert 查重用)
     *
     * @param orderNo     交易单号
     * @param settleScene 结算场景
     * @param reverseRef  反向关联键
     * @return 查询包装器
     */
    default BaseLambdaQueryWrapper<SettleOrderDO> getLwByOrderScene(String orderNo, Integer settleScene, Long reverseRef) {
        return new BaseLambdaQueryWrapper<SettleOrderDO>()
                .notEmptyEq(SettleOrderDO::getOrderNo, orderNo)
                .notNullEq(SettleOrderDO::getSettleScene, settleScene)
                .notNullEq(SettleOrderDO::getReverseRef, reverseRef);
    }
}
