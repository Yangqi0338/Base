package com.newzkl.platform.base.biz.user.model.team.res;

import lombok.Data;

import java.io.Serializable;

/**
 * 我的团队汇总出参
 *
 * <p>供 C 端我的团队页卡片渲染: 直邀总人数 + 我的邀请人昵称</p>
 *
 * @author noah
 */
@Data
public class TeamSummaryRes implements Serializable {

    /**
     * 直邀总人数
     *
     * @ext 与明细列表同查询口径 (inviteAccountId = 当前账号), 已注销被邀人不剔除
     */
    private Long total;

    /**
     * 我的邀请人昵称
     *
     * @ext 当前账号无邀请人时为 null
     */
    private String inviterName;
}
