package com.newzkl.platform.base.biz.order.infrastructure.dao.order;

import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.newzkl.platform.base.biz.order.infrastructure.entity.SkuOrderDO;

import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.res.OrderRefundRes;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
* SKU订单
* @author KC
*/
@Mapper
@Repository
public interface SkuOrderDAO extends BaseMapper<SkuOrderDO> {
    /**
     * 修改SKU发货数量
     * @param orderNo 交易单号
     * @param skuId
     * @param count
     * @return
     */
    int updateSkuDeliverCount(@Param("orderNo") String orderNo, @Param("skuId") Long skuId, @Param("count") Integer count);

    /**
     * SPU 维度售后统计
     *
     * <p>按 order_no + spu_id 聚合 sku_order,
     * 运费取交易单 freight_amount</p>
     *
     * @param wrapper 查询包装器(别名 t)
     * @return SPU 维度售后统计列表
     */
    List<OrderRefundRes> orderRefundResList(@Param(Constants.WRAPPER) AbstractWrapper<?, ?, ?> wrapper);

    /**
     * 修改SKU售后数量
     * @param orderNo 交易单号
     * @param skuId
     * @param count
     * @return
     */
    int updateSkuRefundingCount(@Param("orderNo") String orderNo, @Param("skuId") Long skuId, @Param("count") Integer count);

    /**
     * SKU 售后通过: 按本售后单数量把售后中移位至已售后, 已售后达到购买数量则置目标态
     *
     * <p>同一 SKU 允许多张部分售后并行, 只移位本单数量; 改前已售后 + 本单数量超过购买数量时不更新 (防超退)</p>
     *
     * @param skuOrderNo SKU 订单号
     * @param count      本售后单退款数量
     * @param toState    全退后的 SKU 状态
     * @return 影响行数, 0 表示超退被拦截或 SKU 不存在
     */
    int skuOrderEditForRefundPass(@Param("skuOrderNo") String skuOrderNo, @Param("count") Integer count, @Param("toState") OrderEnum.State toState);

    /**
     * SKU 售后关闭/拒绝: 释放本售后单占用的售后中数量
     *
     * @param skuOrderNo SKU 订单号
     * @param count      本售后单数量
     * @return 影响行数
     */
    int skuOrderEditForRefundClose(@Param("skuOrderNo") String skuOrderNo, @Param("count") Integer count);

    /**
     * 构建 SKU 订单查询条件
     *
     * <p>del_flag 由 {@code @TableLogic} 自动追加。</p>
     *
     * @param skuOrderQuery 查询条件
     * @return 查询包装器
     */
    default BaseLambdaQueryWrapper<SkuOrderDO> getLw(SkuOrderQuery skuOrderQuery) {
        BaseLambdaQueryWrapper<SkuOrderDO> wrapper = new BaseLambdaQueryWrapper<SkuOrderDO>()
                .notEmptyIn(SkuOrderDO::getId, skuOrderQuery.getIdList())
                .notEmptyIn(SkuOrderDO::getSpuId, skuOrderQuery.getSpuIdList())
                .notEmptyIn(SkuOrderDO::getSkuId, skuOrderQuery.getSkuIdList())
                .notEmptyIn(SkuOrderDO::getOrderNo, skuOrderQuery.getOrderNoList())
                .notEmptyIn(SkuOrderDO::getSkuOrderNo, skuOrderQuery.getSkuOrderNoList())
                .notEmptyIn(SkuOrderDO::getOrderState, skuOrderQuery.getOrderStateList())
                .notEmptyLt(SkuOrderDO::getDeliveredTime, skuOrderQuery.getLessDeliverTime())
                .notEmptyLt(SkuOrderDO::getReceiveTime, skuOrderQuery.getLessReceiveTime())
                .notEmptyEq(SkuOrderDO::getRefundingCount, skuOrderQuery.getRefundingCount())
                .notEmptyEq(SkuOrderDO::getSettleSendState, skuOrderQuery.getSettleSendState());
        wrapper.orderBy(skuOrderQuery);
        return wrapper;
    }
}