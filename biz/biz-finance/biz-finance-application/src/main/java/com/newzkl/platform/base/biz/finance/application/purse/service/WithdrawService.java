package com.newzkl.platform.base.biz.finance.application.purse.service;


import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuRollOutRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountWithdrawReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyAuditReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.RollOutApplyVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;

/**
 * 提现业务编排接口
 *
 * @author niu
 */
public interface WithdrawService {

    /**
     * 转出申请
     *
     * @param req 转出申请
     */
    void rollOutApply(RollOutApplyReq req);

    /**
     * 转出申请详情
     *
     * @param id 转出申请
     */
    RollOutApplyVO rollOut(Long id);

    /**
     * 转出申请审核
     *
     * @param req 审核请求
     * @return 汇付转出结果
     */
    HuiFuRollOutRes rollOutApplyAudit(RollOutApplyAuditReq req);

    /**
     * 同步单笔转出三方到账状态
     *
     * @param applyId           转出申请id
     * @param tripartiteTradeNo 汇付全局流水号
     * @param transStat         汇付交易状态 S成功 P处理中 F失败
     * @return true 表示三方已给终态(成功或失败), 可停止重试; false 表示仍在处理或状态未知
     */
    boolean syncRollOutState(Long applyId, String tripartiteTradeNo, String transStat);

    /**
     * 主动查询已审核通过但三方未到账的转出申请, 回写到账状态
     *
     * @return 本轮回写的笔数
     */
    int syncRollOutStates();

    /**
     * 客户三方账户提现
     *
     * @param req 提现请求
     * @return 处理结果
     */
    PlatformResult<Boolean> accountTripartiteWithdraw(AccountWithdrawReq req);
}
