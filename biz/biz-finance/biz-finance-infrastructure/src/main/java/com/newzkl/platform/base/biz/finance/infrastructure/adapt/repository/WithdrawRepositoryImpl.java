package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.WithdrawRepository;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountPurseRollOutDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountWithdrawRecordDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountPurseRollOutDO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountWithdrawRecordDO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AlterWithdrawStateReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyAuditReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.TripartiteWithdrawRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.RollOutApplyVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.WithdrawRecordVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @author niu
 * @description:
 * @date 2023/12/23 13:59
 */
@Repository
@RequiredArgsConstructor
public class WithdrawRepositoryImpl extends RepositorySupport implements WithdrawRepository {

    private final AccountPurseRollOutDAO rollOutDAO;

    private final AccountWithdrawRecordDAO accountWithdrawRecordDAO;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollOutApply(RollOutApplyVO req) {
        AccountPurseRollOutDO accountPurseRollOut = TransferUtils.transfer(req, AccountPurseRollOutDO::new);
        rollOutDAO.insert(accountPurseRollOut);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rollOutApplyAudit(RollOutApplyAuditReq req) {
        int count = rollOutDAO.rollOutApplyAudit(req);
        return count == 1;
    }

    @Override
    public Page<RollOutApplyVO> queryRollOutApplyPage(RollOutApplyQuery query) {
        Page<AccountPurseRollOutDO> pageList = rollOutDAO.selectPage(RepositorySupport.page(query), rollOutDAO.getLw(query));
        return TransferUtils.transferPage(pageList, RollOutApplyVO.class);
    }

    @Override
    public Money sumRollOutApplyAmount(Long accountId, PurseEnum.User accountType, PurseEnum.Type purseType, List<AuditEnum.State> auditStates) {
        if (auditStates == null || auditStates.isEmpty()) {
            return Money.ZERO;
        }
        RollOutApplyQuery query = new RollOutApplyQuery();
        query.setAccountId(accountId);
        query.setAccountType(accountType);
        query.setPurseType(purseType);
        query.setAuditStateList(auditStates);
        return rollOutDAO.sumApplyAmount(query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RollOutApplyVO rollOutApplyDetail(Long id) {
        AccountPurseRollOutDO accountPurseRollOut = rollOutDAO.selectById(id);
        return TransferUtils.transfer(accountPurseRollOut, RollOutApplyVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean alterRollOutTripartiteState(Long applyId, Integer tripartiteState, String tripartiteTradeNo) {
        return rollOutDAO.alterRollOutTripartiteState(applyId, tripartiteState, tripartiteTradeNo) == 1;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean alterRollOutHandlingFee(Long applyId, Money handlingFee) {
        return rollOutDAO.update(null, new LambdaUpdateWrapper<AccountPurseRollOutDO>()
                .eq(AccountPurseRollOutDO::getId, applyId)
                .set(AccountPurseRollOutDO::getHandlingFee, handlingFee)) == 1;
    }

    @Override
    public List<RollOutApplyVO> pendingTripartiteRollOut(int limit) {
        LambdaQueryWrapper<AccountPurseRollOutDO> wrapper = new BaseLambdaQueryWrapper<AccountPurseRollOutDO>()
                .eq(AccountPurseRollOutDO::getAuditState, AuditEnum.State.SUCCESS)
                .and(w -> w.eq(AccountPurseRollOutDO::getTripartiteTradeState, CommonEnum.YesOrNo.NO)
                        .or().isNull(AccountPurseRollOutDO::getTripartiteTradeState))
                .orderByAsc(AccountPurseRollOutDO::getId)
                .last("limit " + limit);
        return TransferUtils.transfers(rollOutDAO.selectList(wrapper), RollOutApplyVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean alterWithdrawState(AlterWithdrawStateReq req) {
        // 状态为0的才允许修改
        // 根据id修改完成时间/三方交易单号|状态
        if (req.getId() == null) {
            return false;
        }
        TripartiteWithdrawRecordQuery query = new TripartiteWithdrawRecordQuery();
        query.setWithdrawId(req.getId());
        query.setState(req.getState());
        int affectRows = accountWithdrawRecordDAO.update(null,
                accountWithdrawRecordDAO.getLw(query).toUpdate()
                        .set(AccountWithdrawRecordDO::getFinishTime, req.getFinishTime())
                        .set(AccountWithdrawRecordDO::getTripartiteTradeNo, req.getTripartiteTradeNo())
                        .set(AccountWithdrawRecordDO::getState, req.getState())
        );
        return affectRows == 1;
    }

    @Override
    public WithdrawRecordVO queryTripartiteWithdrawRecord(Long id) {
        AccountWithdrawRecordDO accountWithdrawRecordDO = accountWithdrawRecordDAO.selectById(id);
        return TransferUtils.transfer(accountWithdrawRecordDO, WithdrawRecordVO.class);
    }

    @Override
    public Page<WithdrawRecordVO> queryTripartiteWithdrawRecordList(TripartiteWithdrawRecordQuery query) {
        Page<AccountWithdrawRecordDO> pageList = accountWithdrawRecordDAO.selectPage(RepositorySupport.page(query),
                accountWithdrawRecordDAO.getLw(query).orderBy(query)
        );
        return TransferUtils.transferPage(pageList, WithdrawRecordVO.class);
    }

}
