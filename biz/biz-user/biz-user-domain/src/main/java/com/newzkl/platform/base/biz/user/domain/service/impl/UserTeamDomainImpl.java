package com.newzkl.platform.base.biz.user.domain.service.impl;

import com.newzkl.platform.base.biz.user.domain.adapt.api.AccountTeamApi;
import com.newzkl.platform.base.biz.user.domain.service.UserTeamDomain;
import com.newzkl.platform.base.biz.user.model.team.res.TeamInviteePageRes;
import com.newzkl.platform.base.biz.user.model.team.res.TeamSummaryRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 我的团队领域服务实现
 *
 * <p>汇总与明细共用同一直邀口径 (经 {@link AccountTeamApi} 走 biz-account);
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
        TeamInviteePageRes page = accountTeamApi.inviteePage(accountId, 1, 1);
        res.setTotal(Objects.isNull(page) || Objects.isNull(page.getTotal()) ? 0L : page.getTotal());
        Long inviterAccountId = accountTeamApi.inviteAccountId(accountId);
        res.setInviterName(Objects.isNull(inviterAccountId) ? null : accountTeamApi.nickname(inviterAccountId));
        log.info("查团队汇总, accountId={}, total={}, inviterAccountId={}", accountId, res.getTotal(), inviterAccountId);
        return res;
    }

    @Override
    public TeamInviteePageRes inviteePage(Long accountId, Integer pageNo, Integer pageSize) {
        return accountTeamApi.inviteePage(accountId, pageNo, pageSize);
    }
}
