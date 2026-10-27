package com.newzkl.platform.base.biz.market.domain.adapt.api;

import java.util.Collection;
import java.util.Map;

/**
 * 门店出站端口(biz-market → biz-store)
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
