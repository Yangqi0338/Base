package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.content.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 门店商品出站端口实现
 *
 * @author KC
 */
@Component("contentStoreGoodsApi")
public class StoreGoodsApiImpl implements StoreGoodsApi {

    @RpcReference
    private StoreGoodsFacade storeGoodsFacade;

    @Override
    public List<StoreGoodsDetailRpcVO> listByIds(List<Long> storeGoodsIdList) {
        if (CollUtil.isEmpty(storeGoodsIdList)) {
            return List.of();
        }
        return storeGoodsFacade.listByIdList(StoreGoodsIdsRpcQuery.of(storeGoodsIdList));
    }

}
