package com.newzkl.platform.base.biz.order.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import lombok.Data;

import java.time.LocalDateTime;

/**
* 结算商品信息表
* @author fang
*/
@Data
public class SettleGoods extends BaseDTO {
	/**
	 * 供应商ID
	 */
	private Long supplierId;
	/**
	 * SPU_ID
	 */
	private Long spuId;
	/**
	 * 下次结算时间
	 */
	private LocalDateTime nextSettleTime;
	/**
	 * 结算次数
	 */
	private Integer settleNum;
	/**
	 * 结算金额
	 */
	private Money settleMoney;
	/**
	 * 结算商品数量
	 */
	private Integer settleGoodsNum;
	/**
	 * 账期修改次数
	 */
	private Integer upNum;

	public void init() {
		this.settleNum = 0;
		this.settleMoney = Money.ZERO;
		this.settleGoodsNum = 0;
		this.upNum = 0;
	}
}