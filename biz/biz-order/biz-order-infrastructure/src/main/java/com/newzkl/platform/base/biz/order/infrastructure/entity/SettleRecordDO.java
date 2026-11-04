package com.newzkl.platform.base.biz.order.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;


import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import lombok.Data;
import org.dromara.autotable.annotation.Index;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
* 结算记录表
* @author KC
*/
@Data
@TableName(autoResultMap = true)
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
	 * 归属结算日期
	 *
	 * <p>一天一供应商一单 (正向/反向各一张); 由 job 在当日创建"空结算单", 节点/appendSettlement 追加金额</p>
	 */
    @Index
	private LocalDate settleDate;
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
	 * 保证金抽成金额
	 *
	 * <p>打款时按供应商配置 depositSettleSub% 从结算金额划入保证金(PROMISE)的部分, 由打款结果回写;
	 * 实际到收益账户 = settleMoney - depositAmount。未打款或反向单为 null/0</p>
	 */
	private Money depositAmount;
	/**
	 * 结算单类型
	 *
	 * @ext 0 正常结算单 / 1 反向结算单 (售后冲正, 金额为负), 见 SettleEnum.RecordType
	 */
	@Index
	private SettleEnum.RecordType recordType;
	/**
	 * 原结算单ID
	 *
	 * <p>仅反向结算单使用: 指向被冲正的原结算单, 原单 + 反向单净额 = 实际应结额。正向单为 null。</p>
	 */
	@Index
	private Long reverseOfRecordId;
	/**
	 * 是否已结算
	 *
	 * <p>二态, 与 settle_order.settled 同口径: NO 未结算 (仍可被节点追加金额并整单重算) /
	 * YES 已结算 (不得再追加, 后续售后冲正须另开反向单)。由结算 job 执行时 CAS 置位,
	 * 兼作重复打款与重复发结算完成消息的门禁。</p>
	 */
    @Index
	private CommonEnum.YesOrNo settled;
}