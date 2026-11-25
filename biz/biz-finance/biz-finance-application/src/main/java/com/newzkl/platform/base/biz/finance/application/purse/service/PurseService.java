package com.newzkl.platform.base.biz.finance.application.purse.service;


import com.newzkl.platform.base.biz.finance.model.purse.req.AmountDistributionReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.MemberPurseRechargeReq;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;

/**
 * 采购金分配编排接口 (平台线下)
 *
 * @author niu
 */
public interface PurseService {

    /**
     * 渠道商自同步采购金
     *
     * @param req 分配请求
     * @return 处理结果
     */
    PlatformResult<Object> channelBalanceSync(AmountDistributionReq req);

    /**
     * 会员钱包平台充值
     *
     * <p>管理端给指定会员的余额/CCI 科目直接入账 (计入可提现累计), 无审核;
     * 幂等: bizNo 五元组查重 + 分布式锁, 同一充值意图重复提交只入账一次</p>
     *
     * @param req 充值请求
     */
    void platformRecharge(MemberPurseRechargeReq req);
}
