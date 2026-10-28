package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.content.domain.adapt.api.InteractionApi;
import com.newzkl.platform.base.biz.user.facade.InteractionFacade;
import com.newzkl.platform.base.biz.user.facade.model.InteractionRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum;
import org.springframework.stereotype.Service;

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
    public Map<Long, Integer> countVideoAction(InteractionEnum.ActionTypeEnum actionType, List<Long> videoIds) {
        return interactionFacade.countVideoAction(actionType, videoIds);
    }
}
