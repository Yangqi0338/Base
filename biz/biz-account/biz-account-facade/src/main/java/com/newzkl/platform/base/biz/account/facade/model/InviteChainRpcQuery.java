package com.newzkl.platform.base.biz.account.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 查邀请祖先链入参
 *
 * <p>按被邀请账号ID查其邀请树祖先链, 账号id序列按代际深度升序, 第 N 项=第 N 代邀请人;
 * 供分佣按代际取链计算</p>
 *
 * @author noah
 */
@Data
public class InviteChainRpcQuery implements Serializable {

    /**
     * 被邀请人账号id
     */
    @NotNull
    private Long descendantAccountId;

    /**
     * 最大追溯深度(含)
     *
     * @ext 空/小于 1 取 4, 对齐分佣首版 1~4 代口径
     */
    private Integer maxDepth;

    /**
     * 构造查邀请祖先链入参 (默认追溯 4 代)
     *
     * @param descendantAccountId 被邀请人账号id
     * @return 查询入参
     */
    public static InviteChainRpcQuery of(Long descendantAccountId) {
        return of(descendantAccountId, null);
    }

    /**
     * 构造查邀请祖先链入参 (可指定追溯深度)
     *
     * @param descendantAccountId 被邀请人账号id
     * @param maxDepth            最大追溯深度(含, 可空, 空/小于 1 取 4)
     * @return 查询入参
     */
    public static InviteChainRpcQuery of(Long descendantAccountId, Integer maxDepth) {
        InviteChainRpcQuery query = new InviteChainRpcQuery();
        query.setDescendantAccountId(descendantAccountId);
        query.setMaxDepth(maxDepth);
        return query;
    }
}
