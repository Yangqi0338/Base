package com.newzkl.platform.base.biz.order.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;


import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import org.dromara.autotable.annotation.Index;

import java.time.LocalDateTime;

/**
* 结算记录表
* @author fang
*/
@Data
@TableName
public class SettleRecordDO extends BaseDO {
	/**
	 * 结算单号
	 */
    @Index
	private String code;
	/**
	 * 供应商ID
	 */
    @Index
	private Long supplierId;
	/**
	 * 结算时间(版本号)
	 */
    @Index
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
}