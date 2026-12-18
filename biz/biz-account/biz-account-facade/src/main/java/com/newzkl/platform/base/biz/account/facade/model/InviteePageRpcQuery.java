package com.newzkl.platform.base.biz.account.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 分页查被邀账号入参
 *
 * <p>按邀请人账号ID分页拉取其直接邀请的账号列表, 团队总人数取同条件 total, 供 C 端我的团队页使用;
 * secondLevel 为 true 时改查间推 (邀请人的邀请人, 即 我→A→B 中的 B, 只算第 2 层)</p>
 *
 * @author noah
 */
@Data
public class InviteePageRpcQuery implements Serializable {

    /**
     * 邀请人账号ID
     *
     * @ext 即被邀账号的 inviteAccountId, 由调用方从登录态取, 禁前端透传
     */
    @NotNull
    private Long inviterAccountId;

    /**
     * 当前页 (1 起, 空/非法取 1)
     */
    private Integer pageNo;

    /**
     * 每页数量 (空/非法取 10)
     */
    private Integer pageSize;

    /**
     * 是否间推口径
     *
     * @ext true 时查 inviterAccountId 的下级 (直邀) 所邀请的账号, 即第 2 层; 空/false 为直推
     */
    private Boolean secondLevel;

    /**
     * 构造分页查被邀账号入参
     *
     * @param inviterAccountId 邀请人账号ID
     * @param pageNo           当前页 (1 起, 可空)
     * @param pageSize         每页数量 (可空)
     * @return 查询入参
     */
    public static InviteePageRpcQuery of(Long inviterAccountId, Integer pageNo, Integer pageSize) {
        return of(inviterAccountId, pageNo, pageSize, Boolean.FALSE);
    }

    /**
     * 构造分页查被邀账号入参 (可指定直推/间推口径)
     *
     * @param inviterAccountId 邀请人账号ID
     * @param pageNo           当前页 (1 起, 可空)
     * @param pageSize         每页数量 (可空)
     * @param secondLevel      是否间推口径 (可空, 空按直推)
     * @return 查询入参
     */
    public static InviteePageRpcQuery of(Long inviterAccountId, Integer pageNo, Integer pageSize, Boolean secondLevel) {
        InviteePageRpcQuery query = new InviteePageRpcQuery();
        query.setInviterAccountId(inviterAccountId);
        query.setPageNo(pageNo);
        query.setPageSize(pageSize);
        query.setSecondLevel(secondLevel);
        return query;
    }
}
