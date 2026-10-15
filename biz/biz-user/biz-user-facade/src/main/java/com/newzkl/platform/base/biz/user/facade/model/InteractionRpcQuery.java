package com.newzkl.platform.base.biz.user.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户互动关系查询入参
 *
 * @author KC
 */
@Data
public class InteractionRpcQuery implements Serializable {

    /**
     * 发起互动的用户ID
     *
     * @ext 为 null 时返回空集合
     */
    private Long followerId;

    /**
     * 按发起互动的用户ID构造查询入参
     *
     * @param followerId 发起互动的用户ID
     * @return 查询入参
     */
    public static InteractionRpcQuery of(Long followerId) {
        InteractionRpcQuery query = new InteractionRpcQuery();
        query.setFollowerId(followerId);
        return query;
    }
}
