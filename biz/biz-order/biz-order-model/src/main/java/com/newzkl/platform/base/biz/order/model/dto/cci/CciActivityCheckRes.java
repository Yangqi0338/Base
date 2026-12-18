package com.newzkl.platform.base.biz.order.model.dto.cci;

import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * CCI 活动下单校验结果 (biz-order 出站 port 出参)
 *
 * <p>活动不存在或不可用时 usable=false, 其余字段为空</p>
 *
 * @author noah
 */
@Data
public class CciActivityCheckRes implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 活动当前是否可用
     */
    private Boolean usable;

    /**
     * 活动ID
     */
    private Long activityId;

    /**
     * 活动编号
     * @ext 订单追溯冗余
     */
    private String activityNo;

    /**
     * 活动名称
     */
    private String activityName;

    /**
     * 结算节点
     * @ext 订单快照落库, 分佣在订单到达该节点时触发
     */
    private CciActivityEnum.SettleNode settleNode;

    /**
     * 售后限制项集合
     * @ext 订单快照按 code list 落库, 取消/售后拦截按此判断
     */
    private List<CciActivityEnum.RefundFlag> refundLimitList;

    /**
     * 命中活动的有效商品 goods_id 集
     * @ext 与入参 goodsIdList 的交集, 口径为 store_goods.goods_id (铺货表SPU ID)
     */
    private List<Long> validGoodsIds;
}
