package com.newzkl.platform.base.biz.account.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 邀请关系绑定入参
 *
 * <p>把被邀请账号挂到邀请账号下, 落邀请树闭包表; 由上游在注册完成后显式调用,
 * 与既有注册邀请字段写入逻辑完全解耦</p>
 *
 * @author noah
 */
@Data
public class InviteTreeBindRpcReq implements Serializable {

    /**
     * 被邀请人账号id
     *
     * @ext 邀请树以账号id为节点端无关, 传账号主键 id 即可
     */
    @NotNull
    private Long descendantAccountId;

    /**
     * 邀请人账号id
     */
    @NotNull
    private Long ancestorAccountId;

    /**
     * 构造邀请关系绑定入参
     *
     * @param descendantAccountId 被邀请人账号id
     * @param ancestorAccountId   邀请人账号id
     * @return 绑定入参
     */
    public static InviteTreeBindRpcReq of(Long descendantAccountId, Long ancestorAccountId) {
        InviteTreeBindRpcReq req = new InviteTreeBindRpcReq();
        req.setDescendantAccountId(descendantAccountId);
        req.setAncestorAccountId(ancestorAccountId);
        return req;
    }
}
