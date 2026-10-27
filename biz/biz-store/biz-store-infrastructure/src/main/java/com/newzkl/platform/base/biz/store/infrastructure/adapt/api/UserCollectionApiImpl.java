package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.user.facade.InteractionFacade;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@link UserCollectionApi} 的跨域实现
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
