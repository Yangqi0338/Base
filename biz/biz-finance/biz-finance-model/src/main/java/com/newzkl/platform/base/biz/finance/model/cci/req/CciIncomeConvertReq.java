package com.newzkl.platform.base.biz.finance.model.cci.req;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * CCI 换算入参
 *
 * <p>记录号为幂等键, 重复调用返回首次换算结果; 发放时点仅留痕, 不参与换算公式</p>
 *
 * @author noah
 */
@Data
public class CciIncomeConvertReq extends BaseReq {

    /**
     * 业务幂等记录号
     * @ext 必填, 同一记录号只换算一次
     */
    private String recordNo;

    /**
     * 该笔金额
     * @ext 分单位 Money, 必须大于 0
     */
    private Money amount;

    /**
     * 发放时点
     * @ext 可空, 空取当前时间
     */
    private LocalDateTime occurredAt;
}
