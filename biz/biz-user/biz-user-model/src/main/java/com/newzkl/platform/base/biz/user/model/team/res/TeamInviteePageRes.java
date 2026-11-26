package com.newzkl.platform.base.biz.user.model.team.res;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 我的团队成员分页出参
 *
 * <p>total 为当前查询口径 (直推或间推) 下被邀账号总数, 与汇总接口同口径</p>
 *
 * @author noah
 */
@Data
public class TeamInviteePageRes implements Serializable {

    /**
     * 被邀账号总数
     *
     * @ext 直推口径 invite_account_id = 当前账号; 间推口径为其直邀下级所邀账号数, 只算第 2 层
     */
    private Long total;

    /**
     * 明细列表
     */
    private List<TeamInviteeRes> list;
}
