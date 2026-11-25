package com.newzkl.platform.base.biz.order.model.vo;

import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 交易单
 * @author KC
 */
@Data
public class OrderVO extends BaseRes {
     /**
      * 交易单号
      */
     private String orderNo;
     /**
      * 订单类型
      */
     private OrderEnum.OrderType orderType;
     /**
      * 外部订单号
      */
     private String outOrderNo;
     /**
     * 收货信息值对象
     */
     private ShipVO shipVO;
     /**
     * 渠道商ID 查询
     */
     private Long channelId;
     /**
      * 视频营销来源ID
      */
     private Long videoId;
     /**
     * 订单备注
     */
     private String remark;
     /**
      * 货款金额
      */
     @JsonUnwrapped
     private OrderAmountVO amount;
     /**
      * 支付时间
      */
     private LocalDateTime payTime;
     /**
      * 支付方式
      */
     private PaymentEnum.PayType payType;
     /**
      * 订单状态
      */
     private OrderEnum.State orderState;
     /**
      * 订单状态流转日志,逗号隔开
      */
     private List<OrderEnum.State> orderStateLog;

    /**
     * 门店ID
     */
    private Long storeId;
    /**
     * C端ID
     */
    private Long memberId;
    /**
     * 供应商ID
     */
    private Long supplierId;
    /**
     * 渠道商名称
     */
    private String channelName;
    /**
     * 商品ID
     */
    private Long spuId;
    /**
     * SPU信息
     */
    private List<OrderSpuInfo> spuInfoList;
    /**
     * 门店SKU ID集合(store_goods dataType=1, 逗号分隔)
     */
    private String storeSkuId;
    /**
     * 门店SPU ID集合(store_goods dataType=0, 逗号分隔)
     */
    private String storeSpuId;

    @JsonUnwrapped(prefix = "spu")
    public OrderSpuInfo getMainSpuInfo(){
        return CollUtil.getFirst(spuInfoList);
    }

    /**
     * 运费结算发送状态
     */
    private CommonEnum.YesOrNo settleSendState;
    /**
     * 发货完成时间
     */
    private LocalDateTime deliveredTime;
    /**
     * 确认收货时间
     */
    private LocalDateTime receiveTime;
    /**
     * 关闭时间
     */
    private LocalDateTime closeTime;
    /**
     * 售后中数量
     */
    private Integer refundingCount;
    /**
     * 收货人手机号
     */
    private String shipPhone;
    /**
     * 下单时间
     */
    private LocalDateTime orderTime;
    /**
     * 扩展字段
     */
    @JsonUnwrapped
    private OrderExt orderExt;
    /**
     * 是否有售后
     */
    private CommonEnum.YesOrNo refund;
    /**
     * 售后状态 当产生售后时有效
     */
    private RefundEnum.State refundState;
    /**
     * 售后类型 0仅退款 1退货退款
     */
    private RefundEnum.RefundType refundType;
    /**
     * 支付倒计时 前端展示用
     */
    private Long remainTime;

    /**
     * CCI 分销活动ID
     * @ext 普通单为 null
     */
    private Long activityId;

    /**
     * CCI 分销活动编号
     */
    private String activityNo;

    /**
     * CCI 分销活动结算节点
     * @ext 下单时自活动快照落库, 普通单为 null
     */
    private CciActivityEnum.SettleNode settleNode;

    /**
     * CCI 分销活动售后限制项集合
     * @ext 取消/售后拦截按此判断, 普通单为 null
     */
    private List<CciActivityEnum.RefundFlag> refundLimitList;


}