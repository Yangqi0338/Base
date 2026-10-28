package com.newzkl.platform.base.biz.goods.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreBatchRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * {@code StoreApi} 的跨域实现
 *
 * <p>经 {@link StoreFacade} 调 biz-store 门店能力。Base 当前为单体, facade 实现与本类
 * 同上下文, 直接按接口注入即可; 将来拆服务时改为远程 consumer, 本类与领域层零改动</p>
 */
@Slf4j
@Component("goodsStoreApi")
public class StoreApiImpl implements StoreApi {

    @RpcReference
    private StoreFacade storeFacade;

    @Override
    public Map<Long, String> mapStoreNames(Collection<Long> storeIds) {
        // 过滤 null 元素, List.copyOf 不容忍 null (历史数据可能存在空门店ID)
        List<Long> idList = storeIds.stream().filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(idList)) {
            return Collections.emptyMap();
        }
        List<StoreInfoRpcVO> stores = storeFacade.batchQueryStoreInfo(StoreBatchRpcQuery.of(idList));
        if (CollUtil.isEmpty(stores)) {
            log.debug("[goods][store] 门店名称批量查询无结果 storeCount={}", idList.size());
            return Collections.emptyMap();
        }
        return stores.stream()
                .filter(store -> store.getId() != null && store.getName() != null)
                .collect(Collectors.toMap(StoreInfoRpcVO::getId, StoreInfoRpcVO::getName, (a, b) -> a));
    }
}
