package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.user.facade.InteractionFacade;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

/**
 * {@code UserFollowApi} 的跨域实现
 *
 * <p>经 {@code InteractionFacade} 调 biz-user 关注关系统计。Base 当前为单体,
 * 直接按接口注入; 将来拆服务时改为远程 consumer, 本类与领域层零改动。</p>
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
