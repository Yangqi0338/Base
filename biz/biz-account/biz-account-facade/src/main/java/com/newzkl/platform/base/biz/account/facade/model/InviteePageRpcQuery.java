package com.newzkl.platform.base.biz.account.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 分页查直邀账号入参
 *
 * <p>按邀请人账号ID分页拉取其直接邀请的账号列表, 团队总人数取同条件 total, 供 C 端我的团队页使用</p>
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
     * 构造分页查直邀账号入参
     *
     * @param inviterAccountId 邀请人账号ID
     * @param pageNo           当前页 (1 起, 可空)
     * @param pageSize         每页数量 (可空)
     * @return 查询入参
     */
    public static InviteePageRpcQuery of(Long inviterAccountId, Integer pageNo, Integer pageSize) {
        InviteePageRpcQuery query = new InviteePageRpcQuery();
        query.setInviterAccountId(inviterAccountId);
        query.setPageNo(pageNo);
        query.setPageSize(pageSize);
        return query;
    }
}
