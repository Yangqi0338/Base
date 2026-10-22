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
     * 备注（汇付三方返回字段）
     */
    private String remark;

}
