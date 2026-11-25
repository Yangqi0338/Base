package com.newzkl.platform.base.biz.order.model.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.biz.order.model.vo.OrderAmountVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderSpuInfo;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.core.model.money.Money;


import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderExt;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.Data;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
* 交易单
* @author KC
*/
@Data
public class OrderDTO extends BaseDTO {
	/**
	 * 订单类型
	 */
	private OrderEnum.OrderType orderType;
	/**
	 * 渠道商ID
	 */
	private Long channelId;
	/**
	 * 供应商ID
	 */
	private Long supplierId;
	/**
	 * 交易单号
	 */
	private String orderNo;
	/**
	 * 外部订单号
	 */
	private String outOrderNo;
	/**
	 * 收货信息值对象
	 */
	private ShipVO shipVO;
	/**
	 * 订单备注
	 */
	private String remark;
		/**
		 * 视频营销来源ID
		 */
		private Long videoId;
	/**
	 * 金额
	 */
    @JsonUnwrapped
	private OrderAmountVO amount;
	/**
	 * 订单状态
	 */
	private OrderEnum.State orderState;
	/**
	 * 支付时间
	 */
	private LocalDateTime payTime;
    /**
     * 支付方式
     */
    private PaymentEnum.PayType payType;
	/**
	 * 订单状态流转日志
	 */
	private List<OrderEnum.State> orderStateLog;
	/**
	 * 门店ID
	 */
	private Long storeId;
    /**
     * 用户ID
     */
    private Long memberId;

    /**
     * 账号id
     */
    private Long accountId;

    /**
     * 门店SKU ID集合(逗号分隔)
     */
    private String storeSkuId;

    /**
     * 门店SPU ID集合
     */
    private String storeSpuId;

    /**
     * spuId
     */
    private String spuId;
    /**
     * 关闭时间
     */
    private LocalDateTime closeTime;
    /**
     * 发货完成时间
     *
     * <p>主单全部发完转待收货时回填</p>
     */
    private LocalDateTime deliveredTime;
    /**
     * 确认收货时间
     *
     * <p>主单转已收货时回填</p>
     */
    private LocalDateTime receiveTime;
    /**
     * 是否有售后
     */
    private CommonEnum.YesOrNo refund;
    /**
     * C端支付状态
     */
    private CommonEnum.YesOrNo memberPayState;
    /**
     * 渠道商支付状态
     */
    private CommonEnum.YesOrNo channelPayState;
    /**
     * 订单拓展信息
     */
    private OrderExt orderExt;

    /**
     * SPU快照信息
     */
    private List<OrderSpuInfo> spuInfoList;

    /**
     * CCI 分销活动ID
     * @ext 普通单为 null
     */
    private Long activityId;

    /**
     * CCI 分销活动编号
     * @ext 追溯冗余
     */
    private String activityNo;

    /**
     * CCI 支付个数
     * @ext 组合支付时回填
     */
    private Money cciPayAmount;

    /**
     * 余额支付金额
     * @ext 组合支付时回填
     */
    private Money balancePayAmount;

    /**
     * 分佣余额总额
     * @ext 分佣发放后回填
     */
    private Money commissionBalanceTotal;

    /**
     * 分佣 CCI 总个数
     * @ext 分佣发放后回填
     */
    private Money commissionCciTotal;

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

	/**
	 * 初始化
     * @param orderCreateCommand 建单命令
     * @param orderId 交易单ID
     * @param skuOrderAmount sku 订单明细(金额汇总源为 sku 级)
     */
	public void init(OrderCreateCommand orderCreateCommand, Long orderId, List<SkuOrderVO> skuOrderAmount) {
		this.id = orderId;
		this.outOrderNo = orderCreateCommand.getOutOrderNo();
		this.shipVO = orderCreateCommand.getShipVO();
		this.channelId = orderCreateCommand.getChannelId();
		this.remark = orderCreateCommand.getRemark();
			this.videoId = orderCreateCommand.getVideoId();
		this.orderType = orderCreateCommand.getOrderType();
        if(OrderEnum.OrderType.MEMBER == orderCreateCommand.getOrderType()){
            this.orderState = OrderEnum.State.NEW;
        }else if(OrderEnum.OrderType.CHANNEL == orderCreateCommand.getOrderType()){
            this.orderState = OrderEnum.State.CHANNEL_WAIT_PAY;
        }
		this.memberPayState = CommonEnum.YesOrNo.NO;
		this.channelPayState = CommonEnum.YesOrNo.NO;

		// 金额汇总: sku 级金额值对象逐项累加, 再算派生金额
		OrderAmountVO amount = OrderAmountVO.buildAmount(
				skuOrderAmount.stream().map(SkuOrderVO::getAmount).collect(java.util.stream.Collectors.toList()));
		// 渠道商支付 = 选品 + 服务费 + 运费 - 优惠; 订单金额(会员显示) = 会员支付 = 铺货 + 运费 - 优惠
		amount.refreshChannelPayAmount();
		amount.setTotalAmount(amount.getStoreAmount().add(amount.getFreightAmount()).subtract(amount.getDiscountAmount()));
		amount.setPayAmount(amount.getTotalAmount());
		this.amount = amount;

		// 首个 sku 派生主单归属(下单按单 SPU 归属)
		SkuOrderVO firstSku = skuOrderAmount.isEmpty() ? null : skuOrderAmount.get(0);
		this.spuId = firstSku == null ? null : String.valueOf(firstSku.getSpuId());
		this.storeId = firstSku == null ? null : firstSku.getStoreId();

		// SPU 快照: 承接订单来源平台 + 首个 sku 明细的 SPU 信息(当前单 spu 下单)
		OrderSpuInfo orderSpuInfo = firstSku == null || firstSku.getSpuInfo() == null
				? new OrderSpuInfo() : firstSku.getSpuInfo();
		orderSpuInfo.setPlatformType(orderCreateCommand.getPlatformType());
		this.supplierId = orderSpuInfo.getSupplierId();
		this.spuInfoList = List.of(orderSpuInfo);

		this.storeSkuId = skuOrderAmount.stream()
                .map(SkuOrderVO::getStoreSkuId)
                .filter(Objects::nonNull)
                .map(String::valueOf)
                .distinct()
                .collect(java.util.stream.Collectors.joining(","));

        // 聚合门店SPU(store_goods dataType=0) ID集合(逗号分隔)
		this.storeSpuId = skuOrderAmount.stream()
				.map(SkuOrderVO::getStoreSpuId)
				.filter(Objects::nonNull)
				.map(String::valueOf)
				.distinct()
				.collect(java.util.stream.Collectors.joining(","));
	}
}
