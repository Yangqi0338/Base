package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * CCI入账逻辑配置
 *
 * <p>以 JSON 串存于字典 {@code DictEnum.Key.CCI_INCOME_CONFIG} (字典码 1017);
 * 初始单价在字典中按分存储、接口按元返回, 比例均为 0-100 百分数</p>
 *
 * @author noah
 */
@Data
public class CciIncomeConfigVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 初始单价 D1
     * @ext 字典 JSON 存分, 接口按元
     */
    private Money initialUnitPrice;

    /**
     * 用户到账比例 A1
     * @ext 0-100 百分数
     */
    private BigDecimal userArrivalRatio;

    /**
     * 资金入账比例 B1
     * @ext 0-100 百分数
     */
    private BigDecimal capitalEntryRatio;

    /**
     * 虚拟资金入账比例 B2
     * @ext 0-100 百分数
     */
    private BigDecimal virtualCapitalEntryRatio;

    /**
     * 提现手续费比例 T1
     * @ext 0-100 百分数
     */
    private BigDecimal withdrawFeeRatio;

    /**
     * 提现进入资金池比例 E1
     * @ext 0-100 百分数
     */
    private BigDecimal withdrawCapitalPoolRatio;

    /**
     * 提现进入虚拟池比例 E2
     * @ext 0-100 百分数
     */
    private BigDecimal withdrawVirtualPoolRatio;
}
