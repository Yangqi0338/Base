package com.newzkl.platform.base.biz.finance.model.pay.res.huifu;

import com.newzkl.platform.base.biz.finance.model.pay.res.TradeBaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 汇付出款回调响应
 *
 * @author niu
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class HuiFuRollOutRes extends TradeBaseRes {

    /**
     * 交易状态 S成功 P处理中 F失败 (查询/回调返回)
     */
    private String transStat;

    /**
     * 备注（汇付三方返回字段）
     */
    private String remark;

}
