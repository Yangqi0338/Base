package com.newzkl.platform.base.biz.user.domain.adapt.api;

import com.newzkl.platform.base.biz.user.model.team.res.TeamInviteePageRes;

/**
 * 团队账号出站 port
 *
 * <p>向 biz-account 取直邀/间推关系与账号展示信息, 领域层只依赖本接口, 不感知远程 facade</p>
 *
 * @author noah
 */
public interface AccountTeamApi {

    /**
     * 分页查被邀账号
     *
     * @param inviterAccountId 邀请人账号ID
     * @param secondLevel      是否间推口径 (true 查其直邀下级所邀账号, 只算第 2 层; false 直邀)
     * @param pageNo           当前页 (1 起, 空/非法取 1)
     * @param pageSize         每页数量 (空/非法取 10)
     * @return 被邀分页结果, 无邀请记录时 total 为 0 列表为空, 每行带该账号直推人数
     */
    TeamInviteePageRes inviteePage(Long inviterAccountId, boolean secondLevel, Integer pageNo, Integer pageSize);

    /**
     * 查账号的邀请人账号ID (account.invite_account_id 字段口径)
     *
     * @param accountId 账号ID
     * @return 邀请人账号ID, 无邀请人返回 null
     *
     * @ext 已被 {@link #inviterAccountId(Long)} (邀请树实时链) 取代, 按 S3 原样保留仅摘除主链调用, 不删
     */
    Long inviteAccountId(Long accountId);

    /**
     * 查账号的邀请人账号ID (邀请树实时链口径)
     *
     * @param accountId 账号ID
     * @return 直接邀请人账号ID (树 depth=1), 无树/无链返回 null
     */
    Long inviterAccountId(Long accountId);

    /**
     * 查账号的直推人数 (树 depth=1)
     *
     * @param accountId 账号ID
     * @return 直推人数, 无树返回 0
     */
    Long directCount(Long accountId);

    /**
     * 查账号的间推人数 (树 depth≥2)
     *
     * @param accountId 账号ID
     * @return 间推人数, 无树返回 0
     */
    Long indirectCount(Long accountId);

    /**
     * 查账号昵称
     *
     * @param accountId 账号ID
     * @return 昵称, 账号不存在返回 null
     */
    String nickname(Long accountId);
}
