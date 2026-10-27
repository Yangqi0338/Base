package com.newzkl.platform.base.biz.user.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import com.newzkl.platform.base.biz.user.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsRandomRpcRes;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * {@link StoreGoodsApi} 默认兜底实现
 *
 * @author KC
 */
@Slf4j
@Component("userStoreGoodsApi")
public class StoreGoodsApiImpl implements StoreGoodsApi {

    @RpcReference
    private StoreGoodsFacade storeGoodsFacade;

    @Override
    public StoreGoodsDetailRpcVO selectById(Long storeGoodsId) {
        if (storeGoodsId == null) {
            return null;
        }
        List<StoreGoodsDetailRpcVO> list = storeGoodsFacade.listByIdList(StoreGoodsIdsRpcQuery.of(List.of(storeGoodsId)));
        return CollUtil.isEmpty(list) ? null : list.get(0);
    }

    @Override
    public List<StoreGoodsDetailRpcVO> listByIds(List<Long> storeGoodsIdList) {
        if (CollUtil.isEmpty(storeGoodsIdList)) {
            return List.of();
        }
        return storeGoodsFacade.listByIdList(StoreGoodsIdsRpcQuery.of(storeGoodsIdList));
    }
}
