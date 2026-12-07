package com.newzkl.platform.base.biz.finance.model.cci.req;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import lombok.Data;

import java.util.List;

/**
 * CCI 换算只读预览入参
 *
 * <p>用于展示侧预算数量估算: 按当前资金池快照逐笔独立计算, 不写资金池、不落换算记录;
 * 预览结果与发放时点按发放口径重算的实际数量可以不一致</p>
 *
 * @author noah
 */
@Data
public class CciIncomePreviewReq extends BaseReq {

    /**
     * 待预览的金额列表
     * @ext 按顺序逐笔独立计算, 每个金额必须大于 0
     */
    private List<Money> amounts;
}
