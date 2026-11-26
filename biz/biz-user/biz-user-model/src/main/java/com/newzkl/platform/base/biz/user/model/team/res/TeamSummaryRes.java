package com.newzkl.platform.base.biz.user.model.team.res;

import lombok.Data;

import java.io.Serializable;

/**
 * 我的团队汇总出参
 *
 * <p>供 C 端我的团队页卡片渲染: 团队总人数 (直推 + 间推) + 我的邀请人昵称</p>
 *
 * @author noah
 */
@Data
public class TeamSummaryRes implements Serializable {

    /**
     * 团队总人数
     *
     * @ext 直推人数 + 间推人数, 已注销被邀人不剔除
     */
    private Long total;

    /**
     * 直推人数
     *
     * @ext 口径 invite_account_id = 当前账号
     */
    private Long directCount;

    /**
     * 间推人数
     *
     * @ext 当前账号直邀下级所邀请的账号数, 即 我→A→B 的 B, 只算第 2 层
     */
    private Long indirectCount;

    /**
     * 我的邀请人昵称
     *
     * @ext 当前账号无邀请人时为 null
     */
    private String inviterName;
}
