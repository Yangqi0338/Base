package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.content.domain.adapt.api.InteractionApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.VideoInteractionSummaryRes;
import com.newzkl.platform.base.biz.user.facade.InteractionFacade;
import com.newzkl.platform.base.biz.user.facade.model.InteractionRpcQuery;
import com.newzkl.platform.base.biz.user.facade.model.InteractionSummaryRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class InteractionApiImpl implements InteractionApi {

    @RpcReference
    private InteractionFacade interactionFacade;

    @Override
    public Set<Long> batchIsFollowed(Long currentUserId) {
        return interactionFacade.batchIsFollowed(InteractionRpcQuery.of(currentUserId));
    }

    @Override
    public Set<Long> batchVideoIsLike(Long currentUserId) {
        return interactionFacade.batchVideoIsLike(InteractionRpcQuery.of(currentUserId));
    }

    @Override
    public Map<Long, VideoInteractionSummaryRes> videoInteractionSummary(List<Long> videoIds) {
        if (CollUtil.isEmpty(videoIds)) {
            return Collections.emptyMap();
        }
        List<InteractionSummaryRpcVO> summaryList = interactionFacade.summaryByTargetTypeAndIdList(
                Collections.singletonList(InteractionEnum.TargetTypeEnum.USER_VIDEO), videoIds);
        if (CollUtil.isEmpty(summaryList)) {
            return Collections.emptyMap();
        }

        Map<Long, VideoInteractionSummaryRes> summaryMap = new HashMap<>(summaryList.size());
        for (InteractionSummaryRpcVO summary : summaryList) {
            if (summary.getTargetId() == null) {
                continue;
            }
            VideoInteractionSummaryRes item = new VideoInteractionSummaryRes();
            item.setLikeNum(summary.getLikeCount() == null ? 0 : summary.getLikeCount());
            item.setShareNum(summary.getShareCount() == null ? 0 : summary.getShareCount());
            summaryMap.put(summary.getTargetId(), item);
        }
        return summaryMap;
    }

    @Override
    public Map<Long, Integer> countVideoAction(InteractionEnum.ActionTypeEnum actionType, List<Long> videoIds) {
        return interactionFacade.countVideoAction(actionType, videoIds);
    }
}
