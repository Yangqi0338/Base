package com.newzkl.platform.base.biz.finance.model.cci.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * CCI 换算记录数据
 *
 * <p>按记录号唯一留痕, 重复换算请求直接返回本记录结果</p>
 *
 * @author noah
 */
@Data
public class CciIncomeRecordDTO {

    /**
     * 主键
     */
    private Long id;

    /**
     * 业务幂等记录号
     */
    private String recordNo;

    /**
     * 该笔金额
     */
    private Money amount;

    /**
     * 旧单价
     * @ext 计算前单价, 8 位小数
     */
    private BigDecimal oldUnitPrice;

    /**
     * 新单价
     * @ext 计算后单价, 8 位小数
     */
    private BigDecimal newUnitPrice;

    /**
     * 换算数量
     * @ext 两位小数向下取整, 按分定点存储
     */
    private Money quantity;

    /**
     * 发放时点
     */
    private LocalDateTime occurredAt;

    /**
     * 是否命中不入池边界
     */
    private Boolean zeroApplied;
}
