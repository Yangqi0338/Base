package com.newzkl.platform.base.biz.account.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 查团队人数入参
 *
 * <p>按邀请树深度区间统计后代账号数量, 区间口径: 直推 (1, 1), 间推 (2, 空), 全团队 (1, 空)</p>
 *
 * @author noah
 */
@Data
public class InviteTeamCountRpcQuery implements Serializable {

    /**
     * 团队视角本人账号id
     */
    @NotNull
    private Long ancestorAccountId;

    /**
     * 深度下限(含)
     *
     * @ext 空取 1
     */
    private Integer minDepth;

    /**
     * 深度上限(含)
     *
     * @ext 空取不限 (全深度)
     */
    private Integer maxDepth;

    /**
     * 构造查团队人数入参 (全团队口径)
     *
     * @param ancestorAccountId 团队视角本人账号id
     * @return 查询入参
     */
    public static InviteTeamCountRpcQuery of(Long ancestorAccountId) {
        return of(ancestorAccountId, null, null);
    }

    /**
     * 构造查团队人数入参 (可指定深度区间)
     *
     * @param ancestorAccountId 团队视角本人账号id
     * @param minDepth          深度下限(含, 可空, 空取 1)
     * @param maxDepth          深度上限(含, 可空, 空取不限)
     * @return 查询入参
     */
    public static InviteTeamCountRpcQuery of(Long ancestorAccountId, Integer minDepth, Integer maxDepth) {
        InviteTeamCountRpcQuery query = new InviteTeamCountRpcQuery();
        query.setAncestorAccountId(ancestorAccountId);
        query.setMinDepth(minDepth);
        query.setMaxDepth(maxDepth);
        return query;
    }
}
