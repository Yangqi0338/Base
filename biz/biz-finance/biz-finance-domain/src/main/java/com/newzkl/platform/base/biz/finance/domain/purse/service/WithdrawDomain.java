package com.newzkl.platform.base.biz.finance.domain.purse.service;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.model.purse.req.*;
import com.newzkl.platform.base.biz.finance.model.purse.vo.*;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.util.List;

/**
 * @author niu
 * @description: 提现接口
 * @date 2023/12/23 13:55
 */
public interface WithdrawDomain {

    /**
     * 转出申请
     *
     * @param req
     * @return
     */
    void rollOutApply(RollOutApplyReq req);

    /**
     * 转出申请审核
     *
     * @param req
     * @return
     */
    boolean rollOutApplyAudit(RollOutApplyAuditReq req);

    /**
     * 查询转出申请分页
     *
     * @param req 转出申请查询
     * @return 转出申请分页
     */
    Page<RollOutApplyVO> queryRollOutApplyPage(RollOutApplyQuery req);

    /**
     * 查询转出申请分页 (含申请人展示信息)
     *
     * <p>管理端列表用, 在 {@link #queryRollOutApplyPage} 基础上按创建人批量回填
     * 申请人昵称/头像; 申请人信息查询失败时降级为不带展示信息, 不阻断列表</p>
     *
     * @param req 转出申请查询
     * @return 转出申请分页 (记录含申请人昵称/头像)
     */
    Page<RollOutApplyVO> queryRollOutApplyPageWithApplicant(RollOutApplyQuery req);

    /**
     * 查询转出申请根据id
     *
     * @param id
     * @return
     */
    RollOutApplyVO rollOutApplyDetail(Long id);

    /**
     * 查询转出申请详情 (含申请人昵称/头像)
     *
     * @param id 转出申请ID
     * @return 转出申请详情; 不存在返回 null
     */
    RollOutApplyVO queryRollOutApplyDetailWithApplicant(Long id);

    /**
     * 更新转出申请三方到账结果
     *
     * @param applyId
     * @param tripartiteState
     * @param tripartiteTradeNo
     * @return
     */
    boolean alterRollOutTripartiteState(Long applyId, Integer tripartiteState, String tripartiteTradeNo);

    /**
     * 回写转出申请手续费
     *
     * @param applyId     转出申请ID
     * @param handlingFee 手续费
     * @return 影响行数为 1 返回 true
     */
    boolean alterRollOutHandlingFee(Long applyId, Money handlingFee);

    /**
     * 查询已审核通过但三方未到账的转出申请
     *
     * @param limit 单批上限
     * @return 转出申请列表
     */
    List<RollOutApplyVO> pendingTripartiteRollOut(int limit);

    /**
     * 更新提现状态
     *
     * @param req
     * @return
     */
    boolean alterWithdrawState(AlterWithdrawStateReq req);

    /**
     * 查询提现记录
     *
     * @param id
     * @return
     */
    WithdrawRecordVO queryTripartiteWithdrawRecord(Long id);

    /**
     * 查询提现记录分页 (回填账户名称与头像)
     *
     * <p>不限定账号范围, 并在当前页按账号批量回填账户名称与头像</p>
     *
     * @param req 三方提现记录查询
     * @return 提现记录分页
     */
    Page<WithdrawRecordVO> queryTripartiteWithdrawRecordList(TripartiteWithdrawRecordQuery req);

    /**
     * 查询提现金额
     *
     * <p>余额按角色映射钱包汇总, 冻结金额取审核中转出申请合计</p>
     *
     * @param identity 登录角色
     * @param accountId 客户id
     * @return 提现金额 (余额/冻结/提现配置)
     */
    WithdrawAmountVO queryWithdrawAmount(AccountEnum.Identity identity, Long accountId);
}
