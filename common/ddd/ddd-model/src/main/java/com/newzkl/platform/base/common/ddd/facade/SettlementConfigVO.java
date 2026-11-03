package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * @author muc_fang
 * @Description:
 * @date 2024/1/811:47
 */
@Data
public class SettlementConfigVO implements Serializable {
    /**
     * 可结算节点: 传输与落库均为数字码 (0=订单完成, 1=订单确认收货, 2=订单完成后N天结算, 天数取 orderTypeDay);
     * 文档工具按枚举名展示, 取值以此码表为准
     */
    private SettleEnum.Type orderType;
    /**
     * 结算周期类型: 传输与落库均为数字码 (0=每月固定, 1=按商品审核通过时间);
     * 文档工具按枚举名展示, 取值以此码表为准
     */
    private EarningsEnum.DataType dataType;
    /**
     * 每月固定天数
     */
    private String dataOne;
    /**
     * 商品审核完成天数
     */
    private String dataTow;
    /**
     * 订单完成后N天结算
     */
    private Integer orderTypeDay;
    /**
     * 最小转出金额
     */
    private Money limitAmount;
}
