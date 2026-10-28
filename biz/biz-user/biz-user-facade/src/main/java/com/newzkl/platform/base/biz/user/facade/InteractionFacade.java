package com.newzkl.platform.base.biz.user.facade;

import com.newzkl.platform.base.biz.user.facade.model.InteractionRpcQuery;
import com.newzkl.platform.base.biz.user.facade.model.InteractionSummaryRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum;

import java.util.List;
import java.util.Map;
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

    Set<Long> batchVideoIsLike(InteractionRpcQuery query);

    /**
     * 按目标类型与目标ID批量汇总点赞/转发数
     *
     * <p>仅供列表类出参装配互动数; 无互动记录的目标不出现在结果中, 由调用方补 0。</p>
     *
     * @param targetTypeList 目标类型列表
     * @param targetIdList   目标ID列表
     * @return 互动汇总列表, 入参为空返回空列表
     */
    List<InteractionSummaryRpcVO> summaryByTargetTypeAndIdList(List<InteractionEnum.TargetTypeEnum> targetTypeList,
                                                               List<Long> targetIdList);

    /**
     * 批量统计视频的互动数量 (分组计数, 按视频ID)
     *
     * <p>用户视频维度, 一条分组计数 SQL; 无互动记录的视频不在返回 Map 中</p>
     *
     * @param actionType 操作类型 (LIKE 点赞 / SHARE 转发)
     * @param videoIds   视频ID集合 (空集合返回空 Map)
     * @return 视频ID → 互动数量
     */
    Map<Long, Integer> countVideoAction(InteractionEnum.ActionTypeEnum actionType, List<Long> videoIds);

    /**
     * 批量设置铺货收藏的有效状态(选品上下架联动)
     *
     * <p>入参为空列表直接返回。</p>
     *
     * @param storeGoodsIds 铺货记录ID集合
     * @param valid         目标有效状态, true=有效, false=无效
     */
    void validUserCollection(List<Long> storeGoodsIds, Boolean valid);

    /**
     * 统计指定用户的粉丝数
     *
     * @param userId 被关注者ID
     * @return 粉丝数, 入参为空返回 0
     */
    int countFollower(Long userId);
}
