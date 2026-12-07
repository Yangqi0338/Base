package com.newzkl.platform.base.biz.finance.domain.cci.service;

import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomePoolViewDTO;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciIncomeConvertReq;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciIncomePreviewReq;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciWithdrawReq;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciIncomeConvertRes;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciIncomePreviewRes;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciWithdrawRes;

/**
 * CCI 币换算领域服务
 *
 * <p>按平台「CCI 入账逻辑配置」与全局资金池把单笔金额换算为 CCI 数量与使用单价;
 * 以记录号幂等, 重复调用返回首次结果且不改动资金池</p>
 *
 * @author noah
 */
public interface CciIncomeDomain {

    /**
     * 换算单笔金额为 CCI 数量
     *
     * @param req 换算入参 (记录号/金额/发放时点)
     * @return 换算结果 (数量/使用单价)
     */
    CciIncomeConvertRes convert(CciIncomeConvertReq req);

    /**
     * 按资金池单价把提现数量换算为提现金额并回写资金池
     *
     * <p>资金池行 FOR UPDATE 加锁; 提现金额与手续费按分向下取整, 资金池按未扣手续费的
     * 全额回写; 池未初始化、单价非正、配置缺失或越界、到账金额非正时显式失败</p>
     *
     * @param req 提现入参 (幂等记录号/提现数量)
     * @return 提现结果 (数量/单价/金额/手续费/到账金额/新单价)
     */
    CciWithdrawRes withdraw(CciWithdrawReq req);

    /**
     * 只读预览金额对应的 CCI 预算数量
     *
     * <p>展示侧使用: 与发放同公式、同参数来源, 按当前资金池快照逐笔独立计算;
     * 不加锁、不写资金池、不落换算记录; 预览数量为预算值, 与发放时点重算的实际数量可以不一致</p>
     *
     * @param req 预览入参 (金额列表, 每个金额必须大于 0)
     * @return 与入参等长的 CCI 数量列表 (两位小数向下取整)
     */
    CciIncomePreviewRes preview(CciIncomePreviewReq req);

    /**
     * 查询资金池展示快照
     *
     * <p>只读快照不加锁: 单价按 V 大于 0 取 S/V, 否则取配置初始单价 D1 (未配置为空);
     * 池未初始化按零返回</p>
     *
     * @return 资金池快照 (S / V / 单价)
     */
    CciIncomePoolViewDTO poolSnapshot();
}
