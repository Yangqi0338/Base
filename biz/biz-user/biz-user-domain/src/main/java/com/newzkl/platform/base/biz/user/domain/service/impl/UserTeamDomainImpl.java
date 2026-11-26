package com.newzkl.platform.base.biz.user.domain.service.impl;

import com.newzkl.platform.base.biz.user.domain.adapt.api.AccountTeamApi;
import com.newzkl.platform.base.biz.user.domain.service.UserTeamDomain;
import com.newzkl.platform.base.biz.user.model.team.enums.TeamTypeEnum;
import com.newzkl.platform.base.biz.user.model.team.res.TeamInviteePageRes;
import com.newzkl.platform.base.biz.user.model.team.res.TeamSummaryRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 我的团队领域服务实现
 *
 * <p>汇总与明细共用 直推/间推 (第 2 层) 双口径 (经 {@link AccountTeamApi} 走 biz-account);
 * 无事务, 纯查询编排</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserTeamDomainImpl implements UserTeamDomain {

    private final AccountTeamApi accountTeamApi;

    @Override
    public TeamSummaryRes teamSummary(Long accountId) {
        TeamSummaryRes res = new TeamSummaryRes();
        long directCount = summaryCount(accountId, false);
        long indirectCount = summaryCount(accountId, true);
        res.setTotal(directCount + indirectCount);
        res.setDirectCount(directCount);
        res.setIndirectCount(indirectCount);
        Long inviterAccountId = accountTeamApi.inviteAccountId(accountId);
        res.setInviterName(Objects.isNull(inviterAccountId) ? null : accountTeamApi.nickname(inviterAccountId));
        log.info("查团队汇总, accountId={}, directCount={}, indirectCount={}, inviterAccountId={}",
                accountId, directCount, indirectCount, inviterAccountId);
        return res;
    }

    @Override
    public TeamInviteePageRes inviteePage(Long accountId, TeamTypeEnum type, Integer pageNo, Integer pageSize) {
        boolean secondLevel = type != null && TeamTypeEnum.INDIRECT == type;
        return accountTeamApi.inviteePage(accountId, secondLevel, pageNo, pageSize);
    }

    /**
     * 取某口径被邀账号总数
     *
     * @param accountId   当前账号ID
     * @param secondLevel 是否间推口径
     * @return 被邀账号总数, 查询无结果为 0
     */
    private long summaryCount(Long accountId, boolean secondLevel) {
        TeamInviteePageRes page = accountTeamApi.inviteePage(accountId, secondLevel, 1, 1);
        return Objects.isNull(page) || Objects.isNull(page.getTotal()) ? 0L : page.getTotal();
    }
}
