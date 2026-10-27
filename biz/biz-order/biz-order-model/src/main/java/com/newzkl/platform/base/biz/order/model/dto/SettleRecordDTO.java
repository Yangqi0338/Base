package com.newzkl.platform.base.biz.order.model.dto;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
* 结算记录表
* @author KC
*/
@Data
public class SettleRecordDTO extends BaseDTO {
	/**
	 * 结算单号
	 */
	private String code;
	/**
	 * 供应商ID
	 */
	private Long supplierId;
	/**
	 * 归属结算日期
	 *
	 * <p>一天一供应商一单; job 当日创建空单, 节点/appendSettlement 追加金额</p>
	 */
	private LocalDate settleDate;
	/**
	 * 结算时间(版本号)
	 */
	private LocalDateTime settleTime;
	/**
	 * 结算金额
	 */
	private Money settleMoney;
	/**
	 * 结算商品数量
	 */
	private Integer settleGoodsNum;
	/**
	 * 货款金额
	 */
	private Money goodsAmount;
	/**
	 * 运费金额
	 */
	private Money freightAmount;
	/**
	 * 售后金额
	 */
	private Money refundAmount;
	/**
	 * 标签
	 */
	private String label;
	/**
	 * 结算单类型
	 */
	private SettleEnum.RecordType recordType;
	/**
	 * 原结算单ID
	 *
	 * <p>仅反向结算单使用: 指向被冲正的原结算单</p>
	 */
	private Long reverseOfRecordId;
	/**
	 * 是否已结算
	 *
	 * @ext NO 未结算 (可追加重算) / YES 已结算 (不得再追加)
	 */
	private CommonEnum.YesOrNo settled;
}