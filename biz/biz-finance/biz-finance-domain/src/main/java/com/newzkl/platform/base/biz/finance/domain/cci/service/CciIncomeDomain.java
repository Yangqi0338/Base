package com.newzkl.platform.base.biz.finance.domain.cci.service;

import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomePoolViewDTO;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciIncomeConvertReq;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciIncomeConvertRes;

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
     * 查询资金池展示快照
     *
     * <p>只读快照不加锁: 单价按 V 大于 0 取 S/V, 否则取配置初始单价 D1 (未配置为空);
     * 池未初始化按零返回</p>
     *
     * @return 资金池快照 (S / V / 单价)
     */
    CciIncomePoolViewDTO poolSnapshot();
}
