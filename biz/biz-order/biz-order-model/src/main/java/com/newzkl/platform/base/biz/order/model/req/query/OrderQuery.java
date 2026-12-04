package com.newzkl.platform.base.biz.order.model.req.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
* 订单
* @author KC
*/
@Data
public class OrderQuery extends BizPageQuery {
    /**
     * 订单类型查询
     */
    private OrderEnum.OrderType orderType;
    /**
     * 支付类型
     */
    private PaymentEnum.PayType payType;
    /**
     * 渠道商ID
     */
    private List<Long> channelIdList;
    public void setChannelId(Long channelId) {
        this.channelIdList = doWrapperList(this.channelIdList, channelId);
    }
    /**
     * 会员ID
     */
    private List<Long> memberIdList;
    public void setMemberId(Long memberId) {
        this.memberIdList = doWrapperList(this.memberIdList, memberId);
    }

    /**
     * 昵称
     */
    private String nickname;
    /**
     * 外部订单号集合
     */
    private List<String> outOrderNoList;

    /**
     * 追加外部订单号
     *
     * @param outOrderNo 外部订单号
     */
    public void setOutOrderNo(String outOrderNo) {
        this.outOrderNoList = doWrapperList(this.outOrderNoList, outOrderNo);
    }

    /**
     * 订单状态集合
     */
    private List<OrderEnum.State> orderStateList;

    /**
     * 追加订单状态
     *
     * @param orderState 订单状态
     */
    public void setOrderState(OrderEnum.State orderState) {
        this.orderStateList = doWrapperList(this.orderStateList, orderState);
    }

    // ===== 语义 order 级字段 =====
    /**
     * SKU_ID集合
     */
    private List<Long> skuIdList;

    /**
     * 追加 SKU_ID
     *
     * @param skuId SKU ID
     */
    public void setSkuId(Long skuId) {
        this.skuIdList = doWrapperList(this.skuIdList, skuId);
    }

    /**
     * 供应商ID集合
     */
    private List<Long> supplierIdList;

    /**
     * 追加供应商ID
     *
     * @param supplierId 供应商ID
     */
    public void setSupplierId(Long supplierId) {
        this.supplierIdList = doWrapperList(this.supplierIdList, supplierId);
    }

    /**
     * 门店ID
     */
    private Long storeId;
    /**
     * 订单ID集合
     */
    private List<Long> orderIdList;

    /**
     * 追加订单ID
     *
     * @param orderId 订单ID
     */
    public void setOrderId(Long orderId) {
        this.orderIdList = doWrapperList(this.orderIdList, orderId);
    }

    /**
     * 交易单号集合
     */
    private List<String> orderNoList;

    /**
     * 追加交易单号
     *
     * @param orderNo 交易单号
     */
    public void setOrderNo(String orderNo) {
        this.orderNoList = doWrapperList(this.orderNoList, orderNo);
    }

    /**
     * SPU名称
     */
    private String spuName;
    /**
     * SPU id 集合
     */
    private List<Long> spuIdList;

    /**
     * 追加 SPU id
     *
     * @param spuId SPU ID
     */
    public void setSpuId(Long spuId) {
        this.spuIdList = doWrapperList(this.spuIdList, spuId);
    }

    /**
     * 渠道商名称
     */
    private String channelName;
    /**
     * 渠道类型
     * @ext 前端传数字 code, Jackson 经 SpuEnum.ChannelType 的 @JsonValue 反序列化为枚举
     */
    private SpuEnum.ChannelType spuChannelType;
    /**
     * 收货人手机号
     */
    private String shipPhone;
    /**
     * 订单价格区间
     * @ext 二元数组 [最小值, 最大值], 单位分
     */
    private Integer[] payAmount;
    /**
     * 支付时间区间
     * @ext 二元数组 [开始, 结束]
     */
    private String[] payTime;
    /**
     * 退款状态
     * @ext 0 未退款 1 退款; 无对应枚举, 保留 Integer
     */
    private Integer refund;
    /**
     * 结算发送状态
     */
    private CommonEnum.YesOrNo settleSendStatus;

    /**
     * 会员删除标记
     * @ext YES 未删除, NO 会员已删除; 会员端查询默认带 YES
     */
    private CommonEnum.YesOrNo showDelFlag;
}
