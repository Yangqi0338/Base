package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.user.facade.InteractionFacade;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

/**
 * {@code UserFollowApi} 默认兜底实现
 *
 * @author KC
 */
@Component
public class UserFollowApiDefaultImpl implements UserFollowApi {

    @RpcReference
    private InteractionFacade interactionFacade;

    /**
     * 统计渠道商(门店)粉丝数
     *
     * @param channelId 渠道ID
     * @return 粉丝数, 无则 0
     */
    @Override
    public Integer countFollower(Long channelId) {
        return interactionFacade.countFollower(channelId);
    }
}
