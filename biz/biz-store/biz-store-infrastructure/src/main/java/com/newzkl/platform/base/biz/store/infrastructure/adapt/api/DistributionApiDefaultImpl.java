package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionRandomInfo;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * {@code DistributionApi} 本域实现
 *
 * @author KC
 */
@Component
public class DistributionApiDefaultImpl implements DistributionApi {

    @Override
    public Map<Long, List<DistributionRandomInfo>> queryRandomDistributionByStoreIdList(List<Long> storeIdList, int limit) {
        // TODO[cross-service]: 远程 market 随机分销查询, 默认空 map
        return Collections.emptyMap();
    }
}
