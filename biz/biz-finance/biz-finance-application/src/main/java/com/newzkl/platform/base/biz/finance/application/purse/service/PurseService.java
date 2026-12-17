package com.newzkl.platform.base.biz.finance.application.purse.service;


import com.newzkl.platform.base.biz.finance.model.purse.req.AmountDistributionReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.CciCoinWithdrawReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.MemberPurseRechargeReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.PurseTransferReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.CciCoinWithdrawRes;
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
     * @param req 充值请求
     */
    void platformRecharge(MemberPurseRechargeReq req);

    /**
     * 会员间钱包转赠 (余额/CCI)
     *
     * <p>转出方取当前登录会员, 校验转赠开关开启、对方为 C 端会员账户且转出方对应科目余额充足后,
     * 同事务完成转出方出账与对方入账; bizNo 幂等, 重复提交跳过</p>
     *
     * @param req 转赠请求
     */
    void transfer(PurseTransferReq req);

    /**
     * CCI 币提现到金豆
     *
     * <p>提现方取当前登录会员: 校验 CCI币提现开关开启、CCI币余额充足后, 按资金池单价
     * 换算并扣手续费入金豆余额; 资金池回写与钱包动账同事务, bizNo 幂等, 重复提交跳过</p>
     *
     * @param req 提现请求 (数量/幂等键)
     * @return 提现结果 (数量/单价/金额/手续费/到账金额/新单价), 重复提交返回 null
     */
    CciCoinWithdrawRes cciCoinWithdraw(CciCoinWithdrawReq req);
}
