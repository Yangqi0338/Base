package com.newzkl.platform.base.biz.order.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;

import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.req.RefundItemCommand;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
* 售后单
* @author fang
*/
@Data
public class RefundDTO extends BaseDTO {
	/**
	 * 售后单号
	 */
	private String code;
	/**
	 * 外部售后单号
	 */
	private String outRefundId;
	/**
	 * 交易单号
	 */
	private String orderNo;
	/**
	 * 订单id
	 */
	private Long orderId;
	/**
	 * 申请人角色
	 */
	private AccountEnum.Identity createRole;
	/**
	 * 订单类型 : 0 渠道商选品下单, 1 c端铺货下单
	 */
	private OrderEnum.OrderType orderType;
	/**
	 * 渠道类型 0 供货商品 1 自营商品
	 */
	private SpuEnum.ChannelType spuChannelType;
	/**
	 * 外部平台来源
	 * @ext 三方单来源, 非外部单为 null
	 */
	private ThirdPartyOrderEnum.PlatformTypeEnum platformType;
	/**
	 * 门店ID
	 */
	private Long storeId;
	/**
	 * 客户ID
	 */
	private Long memberId;
	/**
	 * 渠道商ID
	 */
	private Long channelId;
	/**
	 * 供应商ID
	 */
	private Long supplierId;
	/**
	 * (0,"待渠道商审核"),(2,"待供应商审核"),(4,"待提交物流"),(6,"待确认收货"),(7,"待平台介入"),(8,"平台介入中"),(9,"退款中"),(10,"已完成"),(-2,"已拒绝"),(-4,"已关闭"),
	 */
	private RefundEnum.State refundState;
	/**
	 * 售后类型 0仅退款 1退货退款
	 */
	private RefundEnum.RefundType refundType;
	/**
	 * 售后运费金额
	 */
	private Money freightAmount;
	/**
     * 售后总金额
	 */
	private Money refundAmount;
    /**
     * 渠道商服务费
     */
    private Money serviceAmount;
	/**
	 * 货款金额
	 */
	private Money supplierAmount;
	/**
	 * 选品金额
	 */
	private Money goodsAmount;
	/**
	 * 铺货金额
	 */
	private Money storeAmount;
	/**
	 * 渠道商应返毛利 = Σ(销售价 − 采购价) × 退款比例; 服务费不返还
	 */
	private Money channelMarginAmount;
	/**
	 * 供应商反向金额 = Σ采购价 × 退款比例 (供反向结算使用)
	 */
	private Money supplierReverseAmount;
	/**
	 * 售后原因
	 */
	private String reason;
	/**
	 * 申请说明
	 */
	private String remark;
	/**
	 * 申请图片
	 */
	private String images;
	/**
	 * 联系电话
	 */
	private String phone;
	/**
	 * 物流公司名称
	 */
	private String freightCompanyName;
	/**
	 * 物流单号
	 */
	private String freightNo;
	/**
	 * 收货状态
	 */
	private Integer takeDeliveryState;
	/**
	 * 退款状态
	 */
	private Integer payState;
	/**
	 * 审核完成时间
	 */
	private LocalDateTime auditTime;
	/**
	 * 售后完成时间
	 */
	private LocalDateTime refundTime;
	/**
	 * 状态变化时间
	 */
	private LocalDateTime stateTime;

    /**
     * 商家自动确认截止时间
     */
    private LocalDateTime storeAutoTime;
	/**
	 * 来源状态
	 */
	private Integer fromState;
	/**
	 * 来源订单状态
	 */
	private OrderEnum.State fromOrderState;
	/**
	 * 审核日志
	 */
	private String auditLog;
	/**
	 * 售后流转状态
	 */
	private String refundStateLog;
	/**
	 * 售后明细
	 */
	private List<RefundItemVO> item;
	/**
	 * 拒绝原因
	 */
	private String refuseReason;
	/**
	 * 外部售后地址
	 */
	private String outRefundAddress;

    private RefundExt refundExt;

	/**
	 * 初始化售后单
	 *
	 * <p>金额口径 (2026-10-20 签字 A3):</p>
	 * <ul>
	 *     <li>C 端退款 = Σ[(铺货金额 − 优惠金额) × 退款数量/下单数量] + 运费; 运费一律退且整单只计一次, 不按数量折算</li>
	 *     <li>渠道商返毛利 = Σ[(铺货金额 − 选品金额) × 退款数量/下单数量]</li>
	 *     <li>供应商反向金额 = Σ[选品金额 × 退款数量/下单数量]</li>
	 *     <li>服务费不返还; 分位尾差落最后一行, 保证明细合计 = 总发生额四舍五入</li>
	 * </ul>
	 *
	 * @param refundCommand 售后命令
	 * @param orderRes 交易单聚合
	 * @param skuRefundResMap sku 售后信息映射
	 * @param freightAmount 售后运费 (调用方保证同一 SPU 仅首次退款时传入, 故此处只计一次)
	 */
	public void init(RefundCommand refundCommand, OrderRes orderRes, Map<Long, SkuRefundDTO> skuRefundResMap, Money freightAmount) {
		TransferUtils.transfer(refundCommand, this);
		this.setId(SnowflakeGenerator.getSnowflakeId());
		Map<Long, SkuOrderVO> orderItemVOMap = orderRes.getSkuOrderList().stream().collect(Collectors.toMap(SkuOrderVO::getSkuId, Function.identity()));
		List<RefundItemVO> refundItemList = new ArrayList<>();
		// 各金额按"退款数量/下单数量"折算, 先保留分位小数, 汇总后再做尾差处理
		List<BigDecimal> refundCents = new ArrayList<>();
		List<BigDecimal> storeCents = new ArrayList<>();
		List<BigDecimal> goodsCents = new ArrayList<>();
		List<BigDecimal> supplierCents = new ArrayList<>();
		List<BigDecimal> marginCents = new ArrayList<>();
		for (RefundItemCommand refundItemCommand : refundCommand.getRefundItemCommandList()) {
			SkuRefundDTO skuRefundRes = skuRefundResMap.get(refundItemCommand.getSkuId());
			SkuOrderVO orderItemVO = orderItemVOMap.get(refundItemCommand.getSkuId());
			RefundItemVO refundItem = new RefundItemVO();
			refundItem.setSpuId(skuRefundRes.getSpuId());
			refundItem.setSkuId(refundItemCommand.getSkuId());
			int orderCount = skuRefundRes.getOrderCount() == null
					? (orderItemVO.getCount() == null ? 0 : orderItemVO.getCount()) : skuRefundRes.getOrderCount();
			int refundCount = refundItemCommand.getCount() == null || refundItemCommand.getCount() == 0
					? orderCount : refundItemCommand.getCount();
			refundItem.setCount(refundCount);
			refundItem.setOrderCount(orderCount);
			OrderSkuInfo skuInfo = orderItemVO.getSkuInfo();
			OrderSpuInfo spuInfo = orderItemVO.getSpuInfo();
			OrderAmountVO skuAmount = orderItemVO.getAmount();
			refundItem.setOutSkuId(skuInfo == null ? null : skuInfo.getOutId());
			refundItem.setSpuName(spuInfo == null ? null : spuInfo.getName());
			refundItem.setSpuImg(skuInfo == null ? null : skuInfo.getImg());
			refundItem.setSkuSaleAttribute(skuInfo == null ? null : skuInfo.getSaleAttribute());
			refundItem.setSkuStorePrice(skuInfo == null ? null : skuInfo.getStorePrice());
			refundItem.setSkuOrderNo(skuRefundRes.getSkuOrderNo());
			refundItem.setRefundedCount(skuRefundRes.getRefundedCount());
			BigDecimal ratio = refundRatio(refundCount, orderCount);
			long storeCent = centOf(skuAmount == null ? null : skuAmount.getStoreAmount());
			long goodsCent = centOf(skuAmount == null ? null : skuAmount.getGoodsAmount());
			long supplierCent = centOf(skuAmount == null ? null : skuAmount.getSupplierAmount());
			long discountCent = centOf(skuAmount == null ? null : skuAmount.getDiscountAmount());
			storeCents.add(BigDecimal.valueOf(storeCent).multiply(ratio));
			goodsCents.add(BigDecimal.valueOf(goodsCent).multiply(ratio));
			supplierCents.add(BigDecimal.valueOf(supplierCent).multiply(ratio));
			// C 端退款额 = (铺货金额 − 优惠金额) × 比例; 运费在总单层面加一次
			refundCents.add(BigDecimal.valueOf(storeCent).multiply(ratio)
					.subtract(BigDecimal.valueOf(discountCent).multiply(ratio)));
			// 渠道商毛利 = (销售价 − 采购价) × 比例
			marginCents.add(BigDecimal.valueOf(storeCent - goodsCent).multiply(ratio));
			refundItemList.add(refundItem);
		}
		long[] refundLineCents = roundWithResidue(refundCents);
		long[] storeLineCents = roundWithResidue(storeCents);
		long[] goodsLineCents = roundWithResidue(goodsCents);
		long[] supplierLineCents = roundWithResidue(supplierCents);
		long[] marginLineCents = roundWithResidue(marginCents);
		for (int i = 0; i < refundItemList.size(); i++) {
			RefundItemVO refundItem = refundItemList.get(i);
			refundItem.setRefundAmount(Money.of(refundLineCents[i]));
			refundItem.setSupplierAmount(Money.of(supplierLineCents[i]));
			refundItem.setChannelMarginAmount(Money.of(marginLineCents[i]));
			refundItem.setSupplierReverseAmount(Money.of(goodsLineCents[i]));
		}
		this.orderType = orderRes.getOrderType();
		// SpuOrder 层折叠: order 表已不冗余 spu_channel_type, 改从 sku 订单取(售后单为单 SPU, 各 sku 一致)
		this.spuChannelType = orderRes.getSkuOrderList().get(0).getSpuInfo().getChannelType();
		this.platformType = orderRes.getMainSpuInfo() == null ? null : orderRes.getMainSpuInfo().getPlatformType();
		this.storeId = orderRes.getStoreId();
		this.memberId = orderRes.getMemberId();
		this.setOrderNo(orderRes.getOrderNo());
		this.setOrderId(orderRes.getId());
		this.setSupplierId(orderRes.getSupplierId());
		this.setChannelId(orderRes.getChannelId());
		// 仓库/金额字段同样按退款比例折算, 与明细口径一致
		this.setStoreAmount(Money.of(sumCents(storeLineCents)));
		this.setGoodsAmount(Money.of(sumCents(goodsLineCents)));
		this.setSupplierAmount(Money.of(sumCents(supplierLineCents)));
		this.setChannelMarginAmount(Money.of(sumCents(marginLineCents)));
		this.setSupplierReverseAmount(Money.of(sumCents(goodsLineCents)));
		Money freight = freightAmount == null ? Money.ZERO : freightAmount;
		// 售后总额 = 各行实付折算合计 + 运费 (运费整单只计一次)
		this.setRefundAmount(Money.of(sumCents(refundLineCents)).add(freight));
		this.setServiceAmount(orderRes.getAmount().getServiceAmount());
		this.setFreightAmount(freight);
		this.setRefundState(RefundEnum.State.CHANNEL_WAIT);
		this.setRefundStateLog(RefundEnum.State.CHANNEL_WAIT.getCodeStr());
		this.setItem(refundItemList);
	}

	/**
	 * 退款比例 = 退款数量 / 下单数量, 保留 10 位小数 (下单数量缺失时按整行退款处理)
	 *
	 * @param refundCount 退款数量
	 * @param orderCount 下单数量
	 * @return 比例
	 */
	private static BigDecimal refundRatio(int refundCount, int orderCount) {
		if (orderCount <= 0) {
			return BigDecimal.ONE;
		}
		return BigDecimal.valueOf(refundCount).divide(BigDecimal.valueOf(orderCount), 10, RoundingMode.HALF_UP);
	}

	/**
	 * 取金额分值, null 按 0 处理
	 *
	 * @param money 金额
	 * @return 分
	 */
	private static long centOf(Money money) {
		return money == null || money.isNull() ? 0L : money.getCent();
	}

	/**
	 * 分位四舍五入并对尾差做"末行承担"处理
	 *
	 * <p>各行先按 HALF_UP 取整; 再以精确合计的四舍五入值为准, 把差额补到最后一行,
	 * 保证 Σ行 = 合计且误差不超 1 分。</p>
	 *
	 * @param exactCents 各行精确金额(分, 含小数)
	 * @return 取整后的各行金额(分)
	 */
	private static long[] roundWithResidue(List<BigDecimal> exactCents) {
		long[] lineCents = new long[exactCents.size()];
		BigDecimal exactTotal = BigDecimal.ZERO;
		long roundedTotal = 0L;
		for (int i = 0; i < exactCents.size(); i++) {
			BigDecimal exact = exactCents.get(i);
			long line = exact.setScale(0, RoundingMode.HALF_UP).longValueExact();
			lineCents[i] = line;
			roundedTotal += line;
			exactTotal = exactTotal.add(exact);
		}
		if (lineCents.length > 0) {
			long total = exactTotal.setScale(0, RoundingMode.HALF_UP).longValueExact();
			lineCents[lineCents.length - 1] += total - roundedTotal;
		}
		return lineCents;
	}

	/**
	 * 汇总各行分值
	 *
	 * @param lineCents 各行金额(分)
	 * @return 合计(分)
	 */
	private static long sumCents(long[] lineCents) {
		long total = 0L;
		for (long line : lineCents) {
			total += line;
		}
		return total;
	}
}
