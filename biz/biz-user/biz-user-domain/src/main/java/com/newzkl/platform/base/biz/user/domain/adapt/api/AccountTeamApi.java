package com.newzkl.platform.base.biz.user.domain.adapt.api;

import com.newzkl.platform.base.biz.user.model.team.res.TeamInviteePageRes;

/**
 * 团队账号出站 port
 *
 * <p>向 biz-account 取直邀关系与账号展示信息, 领域层只依赖本接口, 不感知远程 facade</p>
 *
 * @author noah
 */
public interface AccountTeamApi {

    /**
     * 分页查直邀账号
     *
     * @param inviterAccountId 邀请人账号ID
     * @param pageNo           当前页 (1 起, 空/非法取 1)
     * @param pageSize         每页数量 (空/非法取 10)
     * @return 直邀分页结果, 无邀请记录时 total 为 0 列表为空
     */
    TeamInviteePageRes inviteePage(Long inviterAccountId, Integer pageNo, Integer pageSize);

    /**
     * 查账号的邀请人账号ID
     *
     * @param accountId 账号ID
     * @return 邀请人账号ID, 无邀请人返回 null
     */
    Long inviteAccountId(Long accountId);

    /**
     * 查账号昵称
     *
     * @param accountId 账号ID
     * @return 昵称, 账号不存在返回 null
     */
    String nickname(Long accountId);
}
