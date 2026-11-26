package com.newzkl.platform.base.biz.user.domain.service;

import com.newzkl.platform.base.biz.user.model.team.enums.TeamTypeEnum;
import com.newzkl.platform.base.biz.user.model.team.res.TeamInviteePageRes;
import com.newzkl.platform.base.biz.user.model.team.res.TeamSummaryRes;

/**
 * 我的团队领域服务
 *
 * <p>直推口径: 只统计 inviteAccountId = 当前账号 的被邀账号; 间推口径: 直邀下级所邀账号, 即 我→A→B 的 B, 只算第 2 层</p>
 *
 * @author noah
 */
public interface UserTeamDomain {

    /**
     * 团队汇总
     *
     * <p>团队总人数 (直推 + 间推) + 我的邀请人昵称, 卡片一次性取齐</p>
     *
     * @param accountId 当前账号ID
     * @return 汇总出参, 无邀请人时 inviterName 为 null
     */
    TeamSummaryRes teamSummary(Long accountId);

    /**
     * 团队明细分页
     *
     * <p>按口径查被邀账号列表, 按邀请时间倒序</p>
     *
     * @param accountId 当前账号ID
     * @param type      口径 (直推/间推)
     * @param pageNo    当前页 (1 起, 空/非法取 1)
     * @param pageSize  每页数量 (空/非法取 10)
     * @return 被邀账号分页结果
     */
    TeamInviteePageRes inviteePage(Long accountId, TeamTypeEnum type, Integer pageNo, Integer pageSize);
}
