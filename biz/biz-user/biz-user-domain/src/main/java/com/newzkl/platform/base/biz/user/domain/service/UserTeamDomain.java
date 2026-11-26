package com.newzkl.platform.base.biz.user.domain.service;

import com.newzkl.platform.base.biz.user.model.team.res.TeamInviteePageRes;
import com.newzkl.platform.base.biz.user.model.team.res.TeamSummaryRes;

/**
 * 我的团队领域服务
 *
 * <p>直邀口径: 只统计 inviteAccountId = 当前账号 的被邀账号, 不含下级的下级</p>
 *
 * @author noah
 */
public interface UserTeamDomain {

    /**
     * 团队汇总
     *
     * <p>直邀总人数 + 我的邀请人昵称, 卡片一次性取齐</p>
     *
     * @param accountId 当前账号ID
     * @return 汇总出参, 无邀请人时 inviterName 为 null
     */
    TeamSummaryRes teamSummary(Long accountId);

    /**
     * 团队明细分页
     *
     * <p>我直接邀请的账号列表, 按邀请时间倒序</p>
     *
     * @param accountId 当前账号ID
     * @param pageNo    当前页 (1 起, 空/非法取 1)
     * @param pageSize  每页数量 (空/非法取 10)
     * @return 直邀分页结果
     */
    TeamInviteePageRes inviteePage(Long accountId, Integer pageNo, Integer pageSize);
}
