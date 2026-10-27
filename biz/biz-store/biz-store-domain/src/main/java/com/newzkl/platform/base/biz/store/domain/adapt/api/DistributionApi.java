package com.newzkl.platform.base.biz.store.domain.adapt.api;

import java.util.List;
import java.util.Map;

/**
 * 分销域跨服务出站端口 (outbound port)
 *
 * @author KC
 */
public interface DistributionApi {

    /**
     * 按门店ID列表随机查询分销商品
     *
     * @param storeIdList 门店ID列表
     * @param limit       每店随机数量
     * @return 门店ID -> 随机分销商品列表, 无则空 map
     */
    Map<Long, List<DistributionRandomInfo>> queryRandomDistributionByStoreIdList(List<Long> storeIdList, int limit);
}
