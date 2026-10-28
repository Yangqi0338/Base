package com.newzkl.platform.base.biz.user.application.service;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.user.domain.service.UserFollowDomain;
import com.newzkl.platform.base.biz.user.domain.service.UserInteractionDomain;
import com.newzkl.platform.base.biz.user.application.relation.service.UserCollectionService;
import com.newzkl.platform.base.biz.user.facade.InteractionFacade;
import com.newzkl.platform.base.biz.user.facade.model.InteractionRpcQuery;
import com.newzkl.platform.base.biz.user.model.interaction.query.InteractionQuery;
import com.newzkl.platform.base.biz.user.model.interaction.vo.InteractionRPCRes;
import com.newzkl.platform.base.biz.user.model.relation.res.InteractionCountRes;
import com.newzkl.platform.base.biz.user.model.relation.res.UserFollowRes;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class InteractionProvider implements InteractionFacade {

    @Autowired
    private UserFollowDomain userFollowDomain;

    @Autowired
    private UserInteractionDomain userInteractionDomain;

    @Autowired
    private UserCollectionService userCollectionService;

    @Override
    public Set<Long> batchIsFollowed(InteractionRpcQuery rpcQuery) {
        Long followerId = rpcQuery.getFollowerId();
        if (followerId == null) {
            return new HashSet<>();
        }
        List<UserFollowRes> followerList = userFollowDomain.getFollowingList(followerId);
        return followerList.stream()
                .map(UserFollowRes::getUserId)
                .collect(Collectors.toSet());

    }

    @Override
    public Set<Long> batchVideoIsLike(InteractionRpcQuery rpcQuery) {
        Long followerId = rpcQuery.getFollowerId();
        if (followerId == null) {
            return new HashSet<>();
        }
        InteractionQuery query = new InteractionQuery();
        query.setActionType(InteractionEnum.ActionTypeEnum.LIKE);
        query.setTargetType(InteractionEnum.TargetTypeEnum.USER_VIDEO);
        query.setUserId(followerId);
        query.resetQueryList();
        List<InteractionRPCRes> res = userInteractionDomain.getUserInteractionsPage(query).getRecords();
        return res.stream()
                .map(InteractionRPCRes::getTargetId)
                .collect(Collectors.toSet());
    }

    @Override
    public Map<Long, Integer> countVideoAction(InteractionEnum.ActionTypeEnum actionType, List<Long> videoIds) {
        if (actionType == null || CollUtil.isEmpty(videoIds)) {
            return Map.of();
        }
        return userInteractionDomain
                .batchCountTargetInteractions(InteractionEnum.TargetTypeEnum.USER_VIDEO, videoIds, actionType)
                .stream()
                .collect(Collectors.toMap(InteractionCountRes::getTargetId, InteractionCountRes::getCount, (a, b) -> a));
    }

    @Override
    public void validUserCollection(List<Long> storeGoodsIds, Boolean valid) {
        userCollectionService.validUserCollection(storeGoodsIds, valid);
    }

    @Override
    public int countFollower(Long userId) {
        if (userId == null) {
            return 0;
        }
        return userFollowDomain.getFollowerCount(userId);
    }
}
