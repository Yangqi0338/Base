package com.newzkl.platform.base.biz.content.domain.adapt.api;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface InteractionApi {
    Set<Long> batchIsFollowed(Long currentUserId);

    Set<Long> batchVideoIsLike(Long currentUserId);

    /**
     * 批量查询视频互动数
     *
     * @param videoIds 视频ID列表
     * @return 视频ID → 点赞/分享数, 无互动记录的视频不出现在 map 中
     */
    Map<Long, VideoInteractionSummaryRes> videoInteractionSummary(List<Long> videoIds);
}
