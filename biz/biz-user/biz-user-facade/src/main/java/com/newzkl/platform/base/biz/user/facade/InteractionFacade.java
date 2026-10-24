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

    /**
     * 批量设置铺货收藏的有效状态(供 biz-store 选品上下架联动)
     *
     * <p>{@code valid=TRUE}(上架): 把该批 {@code storeGoodsId} 的收藏置为有效;
     * {@code valid=FALSE}(下架): 置为无效。入参为空列表直接返回。</p>
     *
     * @param storeGoodsIds 铺货记录ID集合(铺货表主键)
     * @param valid         目标有效状态, true=有效, false=无效
     */
    void validUserCollection(List<Long> storeGoodsIds, Boolean valid);

    /**
     * 统计指定用户的粉丝数
     *
     * <p>供 biz-store 门店详情展示粉丝数</p>
     *
     * @param userId 被关注者ID
     * @return 粉丝数, 入参为空返回 0
     */
    int countFollower(Long userId);
}
