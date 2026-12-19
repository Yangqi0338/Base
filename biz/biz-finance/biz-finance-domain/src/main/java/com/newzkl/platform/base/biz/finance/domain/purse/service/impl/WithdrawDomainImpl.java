package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.WithdrawRepository;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.TripartitePurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.WithdrawDomain;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseRollOutAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.*;
import com.newzkl.platform.base.biz.finance.model.purse.vo.*;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.utils.BizUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author niu
 * @description:
 * @date 2023/12/23 13:58
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class WithdrawDomainImpl implements WithdrawDomain {

    private final WithdrawRepository withdrawRepository;
    private final AccountPurseRollOutAssembler rollOutAssembler;
    private final AccountPurseDomain accountPurseDomain;
    private final AccountPurseConfigDomain accountPurseConfigDomain;
    private final TripartitePurseDomain tripartitePurseDomain;
    private final AccountApi accountApi;

    @Override
    public void rollOutApply(RollOutApplyReq req) {
        RollOutApplyVO rollOutApplyVO = rollOutAssembler.req2VO(req);
        rollOutApplyVO.setCreatorId(SecurityUtils.getAccountId());
        rollOutApplyVO.setAuditState(AuditEnum.State.AUDITING);
        // 三方到账态必须显式初始化为「未到账」: alterRollOutTripartiteState 的 where 条件按 0 匹配, 留 NULL 审核通过后回写不到账
        rollOutApplyVO.setTripartiteTradeState(CommonEnum.YesOrNo.NO);
        withdrawRepository.rollOutApply(rollOutApplyVO);
    }

    @Override
    public boolean rollOutApplyAudit(RollOutApplyAuditReq req) {
        return withdrawRepository.rollOutApplyAudit(req);
    }

    @Override
    public Page<RollOutApplyVO> queryRollOutApplyPage(RollOutApplyQuery req) {
        return withdrawRepository.queryRollOutApplyPage(req);
    }

    @Override
    public Page<RollOutApplyVO> queryRollOutApplyPageWithApplicant(RollOutApplyQuery req) {
        Page<RollOutApplyVO> page = withdrawRepository.queryRollOutApplyPage(req);
        fillApplicant(page.getRecords());
        return page;
    }

    /**
     * 按创建人批量回填申请人昵称/头像
     *
     * <p>无申请人跳过; 跨域查询失败降级为不带展示信息, 不阻断列表</p>
     */
    private void fillApplicant(List<RollOutApplyVO> records) {
        List<Long> accountIds = records.stream()
                .map(RollOutApplyVO::getCreatorId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (accountIds.isEmpty()) {
            return;
        }
        Map<Long, AccountGroupVO> accountMap = new HashMap<>();
        try {
            for (AccountGroupVO account : accountApi.accounts(null, accountIds)) {
                accountMap.put(account.getId(), account);
            }
        } catch (Exception e) {
            log.error("提现列表申请人信息查询失败, 降级为不带昵称, accountIds={}", accountIds, e);
            return;
        }
        for (RollOutApplyVO record : records) {
            AccountGroupVO account = accountMap.get(record.getCreatorId());
            if (account != null) {
                record.setApplicantNickname(account.getNickname());
                record.setApplicantHead(account.getHead());
            }
        }
    }

    @Override
    public RollOutApplyVO rollOutApplyDetail(Long id) {
        return withdrawRepository.rollOutApplyDetail(id);
    }

    @Override
    public RollOutApplyVO queryRollOutApplyDetailWithApplicant(Long id) {
        RollOutApplyVO detail = withdrawRepository.rollOutApplyDetail(id);
        if (detail != null) {
            fillApplicant(List.of(detail));
        }
        return detail;
    }

    @Override
    public boolean alterRollOutTripartiteState(Long applyId, Integer tripartiteState, String tripartiteTradeNo) {
        return withdrawRepository.alterRollOutTripartiteState(applyId, tripartiteState, tripartiteTradeNo);
    }

    @Override
    public boolean alterRollOutHandlingFee(Long applyId, Money handlingFee) {
        return withdrawRepository.alterRollOutHandlingFee(applyId, handlingFee);
    }

    @Override
    public List<RollOutApplyVO> pendingTripartiteRollOut(int limit) {
        return withdrawRepository.pendingTripartiteRollOut(limit);
    }

    @Override
    public boolean alterWithdrawState(AlterWithdrawStateReq req) {
        return withdrawRepository.alterWithdrawState(req);
    }

    @Override
    public WithdrawRecordVO queryTripartiteWithdrawRecord(Long id) {
        return withdrawRepository.queryTripartiteWithdrawRecord(id);
    }

    @Override
    public Page<WithdrawRecordVO> queryTripartiteWithdrawRecordList(TripartiteWithdrawRecordQuery req) {
        Page<WithdrawRecordVO> page = withdrawRepository.queryTripartiteWithdrawRecordList(req);
        fillWithdrawRecordAccountInfo(page.getRecords());
        return page;
    }

    private void fillWithdrawRecordAccountInfo(List<WithdrawRecordVO> records) {
        List<Long> accountIds = records.stream()
                .map(WithdrawRecordVO::getAccountId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (accountIds.isEmpty()) {
            return;
        }
        Map<Long, AccountGroupVO> accountMap = new HashMap<>();
        try {
            for (AccountGroupVO account : accountApi.accounts(null, accountIds)) {
                accountMap.put(account.getId(), account);
            }
        } catch (Exception e) {
            log.error("提现记录账户信息查询失败, 降级为不带账户名称与头像, accountIds={}", accountIds, e);
            return;
        }
        for (WithdrawRecordVO record : records) {
            AccountGroupVO account = accountMap.get(record.getAccountId());
            if (account != null) {
                record.setAccountName(account.getNickname());
                record.setAccountHead(account.getHead());
            }
        }
    }

    @Override
    public WithdrawAmountVO queryWithdrawAmount(AccountEnum.Identity identity, Long accountId) {
        PurseEnum.User accountType = PurseEnum.User.getByRole(identity);
        WithdrawAmountVO vo = new WithdrawAmountVO();
        vo.setIdentity(identity);
        vo.setAccountId(accountId);

        // 1、余额汇总 (按角色映射固定钱包)
        AccountPurseQuery purseQuery = new AccountPurseQuery();
        purseQuery.setAccountId(accountId);
        purseQuery.setAccountType(accountType);
        purseQuery.setPurseTypeList(resolveWithdrawPurseTypes(accountType));
        List<AccountPurseVO> purses = accountPurseDomain.queryAccountPurse(purseQuery);
        vo.setTotalAmount(Money.sumBy(purses, AccountPurseVO::getTotalAmount));
        vo.setAmount(Money.sumBy(purses, AccountPurseVO::getAmount));

        // 2、冻结金额 = 审核中转出申请合计 (旧契约 blockAmount 为元字符串)
        RollOutApplyQuery rollOutQuery = new RollOutApplyQuery();
        rollOutQuery.setAccountId(accountId);
        rollOutQuery.setAccountType(accountType);
        rollOutQuery.setAuditStateList(List.of(AuditEnum.State.AUDITING));
        List<RollOutApplyVO> rollOutApplyList = withdrawRepository.queryRollOutApplyPage(rollOutQuery).getRecords();
        Money frozenAmount = Money.sumBy(rollOutApplyList, RollOutApplyVO::getApplyAmount);
        vo.setBlockAmount(frozenAmount);

        // 3、提现配置
        vo.setConfig(buildWithdrawConfig(accountType));

        // 4、汇付开户状态 (未开户/无记录时为 null)
        AccountTripartitePurseVO tripartitePurse = tripartitePurseDomain.detail(accountId);
        if (tripartitePurse != null) {
            vo.setUserStatus(tripartitePurse.getUserStatus());
        }
        return vo;
    }

    /**
     * 按客户类型解析可提现钱包范围: 渠道商取商品分润账户, 供应商取商品货款结余账户,
     * 会员取余额账户, 其余 (含未映射角色) 取全部计入总账户的钱包
     */
    private List<PurseEnum.Type> resolveWithdrawPurseTypes(PurseEnum.User accountType) {
        if (accountType == PurseEnum.User.CHANNEL) {
            return List.of(PurseEnum.Type.GOODS_INCOME);
        }
        if (accountType == PurseEnum.User.SUPPLIER) {
            return List.of(PurseEnum.Type.SUPPLIER_INCOME);
        }
        if (accountType == PurseEnum.User.MEMBER) {
            return List.of(PurseEnum.Type.BALANCE);
        }
        return Arrays.stream(PurseEnum.Type.values())
                .filter(PurseEnum.Type::isTotalRelation)
                .toList();
    }

    /**
     * 提现配置: 渠道商与会员共用渠道提现配置 (CHANNEL_CONFIG), 其余返回零值兜底
     */
    private WithdrawConfigVO buildWithdrawConfig(PurseEnum.User accountType) {
        WithdrawConfigVO config = new WithdrawConfigVO().init();
        if (accountType == PurseEnum.User.CHANNEL || accountType == PurseEnum.User.MEMBER) {
            ChannelConfigVO channelConfig = accountPurseConfigDomain.defaultChannelConfig();
            if (channelConfig != null) {
                config.setMinAmount(channelConfig.getMinimumWithdrawalAmount());
                config.setMaxAmount(channelConfig.getMaximumDailyWithdrawalAmount());
                // withdrawalFee 千分制整数原值存入, 折算口径见 checkRollOutApply (/10)
                config.setWithdrawalFee(channelConfig.getWithdrawalFee() );
            }
        }
        return config;
    }
}
