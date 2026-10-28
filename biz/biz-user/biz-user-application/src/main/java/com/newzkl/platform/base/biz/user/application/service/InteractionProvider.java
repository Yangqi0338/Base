package com.newzkl.platform.base.biz.user.application.service;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.user.domain.service.UserFollowDomain;
import com.newzkl.platform.base.biz.user.domain.service.UserInteractionDomain;
import com.newzkl.platform.base.biz.user.application.relation.service.UserCollectionService;
import com.newzkl.platform.base.biz.user.facade.InteractionFacade;
import com.newzkl.platform.base.biz.user.facade.model.InteractionRpcQuery;
import com.newzkl.platform.base.biz.user.facade.model.InteractionSummaryRpcVO;
import com.newzkl.platform.base.biz.user.model.interaction.query.InteractionQuery;
import com.newzkl.platform.base.biz.user.model.interaction.vo.InteractionRPCRes;
import com.newzkl.platform.base.biz.user.model.relation.res.InteractionCountRes;
import com.newzkl.platform.base.biz.user.model.relation.res.UserFollowRes;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum.ActionTypeEnum;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum.TargetTypeEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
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
    public List<InteractionSummaryRpcVO> summaryByTargetTypeAndIdList(List<TargetTypeEnum> targetTypeList,
                                                                      List<Long> targetIdList) {
        if (CollUtil.isEmpty(targetTypeList) || CollUtil.isEmpty(targetIdList)) {
            return Collections.emptyList();
        }
        List<InteractionCountRes> countList = userInteractionDomain.batchCountTargetInteractions(targetTypeList, targetIdList);
        if (CollUtil.isEmpty(countList)) {
            return Collections.emptyList();
        }

        Map<String, InteractionSummaryRpcVO> summaryMap = new LinkedHashMap<>();
        for (InteractionCountRes count : countList) {
            if (count.getTargetId() == null) {
                continue;
            }
            String key = count.getTargetType() + "_" + count.getTargetId();
            InteractionSummaryRpcVO summary = summaryMap.computeIfAbsent(key, k -> {
                InteractionSummaryRpcVO item = new InteractionSummaryRpcVO();
                item.setTargetType(count.getTargetType());
                item.setTargetId(count.getTargetId());
                item.setLikeCount(0);
                item.setShareCount(0);
                return item;
            });
            if (ActionTypeEnum.LIKE.getCode().equals(count.getActionType())) {
                summary.setLikeCount(count.getCount());
            } else if (ActionTypeEnum.SHARE.getCode().equals(count.getActionType())) {
                summary.setShareCount(count.getCount());
            }
        }
        return new ArrayList<>(summaryMap.values());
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
