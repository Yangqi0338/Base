package com.newzkl.platform.base.biz.order.model.res;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * @author KC
 * 
 * @date
 */
@Data
@NoArgsConstructor
public class OrderCreateRes implements Serializable {
    /**
     * 交易单ID
     */
    private Long orderId;
    private String orderNo;
    /**
     * CCI 分销活动ID
     *
     * @ext 下单入参原样回显, 未传活动时为 null; 预下单缓存随单保存, 查询预提交订单接口同样返回
     */
    private Long activityId;
    /**
     * 活动快照结算节点
     *
     * @ext 预下单校验时自活动快照暂存, 订单落库后绑定活动订单关联表, 不落订单列
     */
    private CciActivityEnum.SettleNode settleNode;
    /**
     * 活动快照售后限制项集合
     *
     * @ext 预下单校验时自活动快照暂存, 订单落库后绑定活动订单关联表, 不落订单列
     */
    private List<CciActivityEnum.RefundFlag> refundLimitList;
    /**
     * 交易单状态
     */
    private OrderEnum.State orderState;
    /**
     * 交易单聚合
     */
    private OrderRes orderAgg;

    /**
     * 支付倒计时
     */
    private Long remainTime;


    public OrderCreateRes(Long orderId, String orderNo, OrderEnum.State orderState, OrderRes orderAgg) {
        this.orderId = orderId;
        this.orderNo = orderNo;
        this.orderState = orderState;
        this.orderAgg = orderAgg;
    }

    /**
     * 商品审核存证业务编号取值 (链存证切面注入口径)
     *
     * <p>取首行 sku 的 spuId 反查 GOODS_AUDIT 存证, 与铺货商品详情同口径; 多商品单仅按首行取号,
     * 无 sku 行或 spuId 为空时返回 null 不注入</p>
     */
    @JsonIgnore
    @ChainBizNoField(bizType = BlockchainEnum.BizType.GOODS_AUDIT, accountType = PurseEnum.User.SUPPLIER)
    public Long getEvidenceSpuId() {
        if (orderAgg == null || orderAgg.getSkuOrderList() == null || orderAgg.getSkuOrderList().isEmpty()) {
            return null;
        }
        return orderAgg.getSkuOrderList().get(0).getSpuId();
    }
}
