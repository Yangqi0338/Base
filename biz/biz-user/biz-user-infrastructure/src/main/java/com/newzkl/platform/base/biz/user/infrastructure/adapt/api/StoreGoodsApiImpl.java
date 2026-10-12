package com.newzkl.platform.base.biz.user.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.user.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsRandomRpcRes;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * {@link StoreGoodsApi} 的跨域实现
 *
 * <p>经 {@code StoreGoodsFacade} 调 biz-store 的铺货能力。对等旧
 * {@code @DubboReference IDistributionRpcFacade}: Base 当前为单体, facade 实现
 * 与本类同上下文, 直接按接口注入即可; 将来拆服务时改为远程 consumer, 本类与领域层零改动。</p>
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
        List<StoreGoodsDetailRpcVO> list = storeGoodsFacade.listByIdList(List.of(storeGoodsId));
        return CollUtil.isEmpty(list) ? null : list.get(0);
    }

    @Override
    public List<StoreGoodsDetailRpcVO> listByIds(List<Long> storeGoodsIdList) {
        if (CollUtil.isEmpty(storeGoodsIdList)) {
            return List.of();
        }
        return storeGoodsFacade.listByIdList(storeGoodsIdList);
    }

    @Override
    public Map<Long, List<StoreGoodsRandomRpcRes>> queryRandomDistributionByStoreIdList(List<Long> storeIdList, Integer limitNum) {
        if (CollUtil.isEmpty(storeIdList)) {
            return Map.of();
        }
        return storeGoodsFacade.queryRandomDistributionByStoreIdList(storeIdList, limitNum);
    }
}
