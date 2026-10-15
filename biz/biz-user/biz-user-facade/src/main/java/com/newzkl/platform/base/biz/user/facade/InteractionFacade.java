package com.newzkl.platform.base.biz.user.facade;

import com.newzkl.platform.base.biz.user.facade.model.InteractionRpcQuery;

import java.util.List;
import java.util.Set;

/**
 * 用户互动关系跨域服务
 *
 * @author KC
 */
public interface InteractionFacade {

    /**
     * 查询用户已关注的用户ID集合
     *
     * @param query 互动查询入参(发起用户ID为 null 时返回空集合)
     * @return 已关注用户ID集合
     */
    Set<Long> batchIsFollowed(InteractionRpcQuery query);

    /**
     * 查询用户已点赞的视频ID集合
     *
     * @param query 互动查询入参(发起用户ID为 null 时返回空集合)
     * @return 已点赞视频ID集合
     */
    Set<Long> batchVideoIsLike(InteractionRpcQuery query);
}
