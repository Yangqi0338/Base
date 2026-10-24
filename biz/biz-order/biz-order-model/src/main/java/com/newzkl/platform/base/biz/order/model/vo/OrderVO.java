package com.newzkl.platform.base.biz.order.model.vo;

import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 交易单(SpuOrder 层折叠后, 合并原 SpuOrderVO 字段, 语义 order 级)
 * @author fang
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
      * 会员信息
      */
     @JsonUnwrapped(prefix = "member")
     private OrderAccountInfo member;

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
     * SKU总数
     */
    private Integer skuCount;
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
    private OrderExt orderExt;
    /**
     * 门店名称
     */
    private String storeName;
    /**
     * 门店头像
     */
    private String storeHead;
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
     * 链上存证状态
     * @ext 与存证记录表 evidence_state 同值域, 见 {@link EvidenceStateEnum} (2=已上链终态); null=排队中/未上链
     */
    private EvidenceStateEnum evidenceState;
    /**
     * 链上存证编号
     * @ext 上链成功后回填, 格式 CKC-{yyyyMMdd}-{雪花36进制}
     */
    private String evidenceNo;
    /**
     * 链上交易 hash
     * @ext 伪存证为 null, 真链由存证平台返回
     */
    private String chainTxHash;

    /**
     * 是否可发起售后
     *
     * @return 订单状态非完成/关闭 且 售后中数量未覆盖全部 sku 时为 true
     */
    public CommonEnum.YesOrNo getHasRefund() {
        boolean isOrderStateForbid = (orderState != null) && (orderState == OrderEnum.State.SUCCESS || orderState == OrderEnum.State.CLOSE);
        boolean isSkuCountEqualRefunding = false;
        if (skuCount != null && refundingCount != null) {
            isSkuCountEqualRefunding = skuCount.equals(refundingCount);
        }
        return CommonEnum.YesOrNo.getByBool(!isOrderStateForbid && !isSkuCountEqualRefunding);
    }
}