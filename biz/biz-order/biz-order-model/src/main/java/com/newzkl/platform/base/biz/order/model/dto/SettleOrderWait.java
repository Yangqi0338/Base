package com.newzkl.platform.base.biz.order.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
* 待结算订单信息表
* @author fang
*/
@Data
public class SettleOrderWait extends BaseDTO {
	/**
	 * 供应商ID
	 */
	private Long supplierId;
	/**
	 * 交易单号
	 */
	private String orderNo;
	/**
	 * sku订单ID
	 */
	private Long skuOrderId;
	/**
	 * 类型 0 商品 1 运费 2 售后冲正
	 */
	private Integer type;
	/**
	 * 订单结算金额
	 */
	private Money orderMoney;
	/**
	 * SPU_ID
	 */
	private Long spuId;
	/**
	 * SKU_ID
	 */
	private Long skuId;
	/**
	 * sku数量
	 */
	private Integer skuCount;
	/**
	 * 结算状态: 0 待结算, 1 已结算; 落库 0/1, 见 {@link CommonEnum.YesOrNo}
	 */
	private CommonEnum.YesOrNo settleState;
	/**
	 * 结算时间
	 */
	private LocalDateTime settleTime;
	/**
	 * 售后单ID
	 */
	private Long refundId;
	/**
	 * 结算单ID
	 */
	private Long settleRecordId;
	/**
	 * 原结算单ID
	 *
	 * <p>仅 type=2 售后冲正行使用: 记录被冲正的原结算单, 生成反向结算单时回填
	 * {@code reverse_of_record_id}。正向待结算行为 null。</p>
	 */
	private Long sourceSettleRecordId;
	/**
	 * 售后状态
	 */
	private RefundEnum.State refundState;


	/**
	 * 结算时间节点(时间戳)
	 */
	private Long settleTimeNode;
	public void init() {
		this.settleState = CommonEnum.YesOrNo.NO;
		this.refundState = RefundEnum.State.CHANNEL_WAIT;
	}
}