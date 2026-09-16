package com.newzkl.platform.base.biz.market.domain.adapt.api;

import java.util.Collection;
import java.util.Map;

/**
 * 门店出站端口(biz-market → biz-store)
 *
 * <p>按 biz 间调用规范: 端口落 domain {@code adapt/api}, 实现落 infrastructure
 * {@code adapt/api} 以 {@code @RpcReference} 调对端 {@code StoreFacade}。
 * 对等旧 {@code @DubboReference IStoreFacade#batchQueryStoreInfo} 的门店名富化用途。</p>
 *
 * @author KC
 */
public interface StoreApi {

    /**
     * 按门店ID批量映射门店名称
     *
     * @param storeIds 门店ID集合
     * @return 门店ID → 门店名称(查不到的门店不出现在 map 中)
     */
    Map<Long, String> mapStoreNames(Collection<Long> storeIds);
}
