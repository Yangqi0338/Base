package com.newzkl.platform.base.biz.finance.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.model.purse.req.AlterWithdrawStateReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyAuditReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.TripartiteWithdrawRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.RollOutApplyVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.WithdrawRecordVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;

import java.util.List;

/**
 * @author niu
 * @description: 提现业务数据服务接口
 * @date 2023/12/23 13:59
 */
public interface WithdrawRepository {

    /**
     * 转出申请
     *
     * @param req
     * @return
     */
    void rollOutApply(RollOutApplyVO req);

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
     * 汇总转出申请金额
     *
     * <p>钱包「提现中/已提现金额」口径: 指定审核状态集合的申请金额 (apply_amount) 合计, 不扣手续费</p>
     *
     * @param accountId 申请人账号ID
     * @param accountType 客户类型
     * @param purseType 账户科目
     * @param auditStates 审核状态集合 (AuditEnum.State 口径, 与落库类型一致), 不允许为空
     * @return 申请金额合计, 无行返回 0
     */
    Money sumRollOutApplyAmount(Long accountId, PurseEnum.User accountType, PurseEnum.Type purseType, List<AuditEnum.State> auditStates);

    /**
     * 查询转出申请根据id
     *
     * @param id
     * @return
     */
    RollOutApplyVO rollOutApplyDetail(Long id);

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
     * 查询提现记录分页
     *
     * @param req 三方提现记录查询
     * @return 提现记录分页
     */
    Page<WithdrawRecordVO> queryTripartiteWithdrawRecordList(TripartiteWithdrawRecordQuery req);

}
