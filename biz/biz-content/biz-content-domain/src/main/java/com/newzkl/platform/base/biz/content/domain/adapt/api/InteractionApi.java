package com.newzkl.platform.base.biz.content.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface InteractionApi {
    Set<Long> batchIsFollowed(Long currentUserId);

    Set<Long> batchVideoIsLike(Long currentUserId);

    /**
     * 批量统计视频互动数量 (按视频ID分组, 无记录的视频不在 Map 中)
     *
     * @param actionType 操作类型 (LIKE 点赞 / SHARE 转发)
     * @param videoIds   视频ID集合 (空集合返回空 Map)
     * @return 视频ID → 互动数量
     */
    Map<Long, Integer> countVideoAction(InteractionEnum.ActionTypeEnum actionType, List<Long> videoIds);
}
