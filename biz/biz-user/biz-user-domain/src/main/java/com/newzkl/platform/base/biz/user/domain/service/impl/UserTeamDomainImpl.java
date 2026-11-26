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
 * <p>汇总计数与邀请人取邀请树实时链 (树为唯一真源, 无树账号全 0/null), 明细页双口径
 * (直推/间推, 第 2 层) 经 {@link AccountTeamApi} 走 biz-account; 无事务, 纯查询编排</p>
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
        Long directCount = accountTeamApi.directCount(accountId);
        Long indirectCount = accountTeamApi.indirectCount(accountId);
        long direct = Objects.isNull(directCount) ? 0L : directCount;
        long indirect = Objects.isNull(indirectCount) ? 0L : indirectCount;
        res.setTotal(direct + indirect);
        res.setDirectCount(direct);
        res.setIndirectCount(indirect);
        Long inviterAccountId = accountTeamApi.inviterAccountId(accountId);
        res.setInviterName(Objects.isNull(inviterAccountId) ? null : accountTeamApi.nickname(inviterAccountId));
        log.info("查团队汇总, accountId={}, directCount={}, indirectCount={}, inviterAccountId={}",
                accountId, direct, indirect, inviterAccountId);
        return res;
    }

    @Override
    public TeamInviteePageRes inviteePage(Long accountId, TeamTypeEnum type, Integer pageNo, Integer pageSize) {
        boolean secondLevel = type != null && TeamTypeEnum.INDIRECT == type;
        return accountTeamApi.inviteePage(accountId, secondLevel, pageNo, pageSize);
    }
}
