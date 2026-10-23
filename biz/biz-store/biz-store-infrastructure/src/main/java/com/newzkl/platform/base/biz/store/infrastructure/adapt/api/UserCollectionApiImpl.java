package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.user.facade.InteractionFacade;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@link UserCollectionApi} 的跨域实现
 *
 * <p>经 {@code InteractionFacade} 调 biz-user 的收藏有效性能力。Base 当前为单体,
 * facade 实现与本类同上下文, 直接按接口注入即可; 将来拆服务时改为远程 consumer, 本类与领域层零改动。</p>
 *
 * @author KC
 */
@Component("storeUserCollectionApi")
public class UserCollectionApiImpl implements UserCollectionApi {

    @RpcReference
    private InteractionFacade interactionFacade;

    @Override
    public void validUserCollection(List<Long> storeGoodsIds, Boolean valid) {
        interactionFacade.validUserCollection(storeGoodsIds, valid);
    }
}
