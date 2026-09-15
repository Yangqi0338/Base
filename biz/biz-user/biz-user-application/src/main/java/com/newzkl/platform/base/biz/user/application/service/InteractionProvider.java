package com.newzkl.platform.base.biz.user.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.user.domain.service.UserFollowDomain;
import com.newzkl.platform.base.biz.user.domain.service.UserInteractionDomain;
import com.newzkl.platform.base.biz.user.facade.InteractionFacade;
import com.newzkl.platform.base.biz.user.model.interaction.query.BatchInteractionQuery;
import com.newzkl.platform.base.biz.user.model.interaction.query.InteractionQuery;
import com.newzkl.platform.base.biz.user.model.interaction.vo.InteractionRPCVO;
import com.newzkl.platform.base.biz.user.model.relation.res.InteractionCountRes;
import com.newzkl.platform.base.biz.user.model.relation.res.UserFollowRes;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class InteractionProvider implements InteractionFacade {

    @Autowired
    private UserFollowDomain userFollowDomain;

    @Autowired
    private UserInteractionDomain userInteractionDomain;

    @Override
    public Set<Long> batchIsFollowed(Long followerId) {
        if (followerId == null) {
            return new HashSet<>();
        }
        List<UserFollowRes> followerList = userFollowDomain.getFollowingList(followerId);
        return followerList.stream()
                .map(UserFollowRes::getUserId)
                .collect(Collectors.toSet());

    }

    @Override
    public Set<Long> batchVideoIsLike(Long followerId) {
        if (followerId == null) {
            return new HashSet<>();
        }
        InteractionQuery query = new InteractionQuery();
        query.setActionType(InteractionEnum.ActionTypeEnum.LIKE);
        query.setTargetType(InteractionEnum.TargetTypeEnum.USER_VIDEO);
        query.setUserId(followerId);
        query.resetQueryList();
        List<InteractionRPCVO> res = userInteractionDomain.getUserInteractionsPage(query).getRecords();
        return res.stream()
                .map(InteractionRPCVO::getTargetId)
                .collect(Collectors.toSet());
    }
}
