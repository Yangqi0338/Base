package com.newzkl.platform.base.biz.order.domain.adapt.api;

import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckQuery;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckRes;

/**
 * CCI 分销活动出站端口
 *
 * <p>下单链路需要校验活动可用性并拍快照时经本端口取数: 活动归属市场域, 由基础设施层实现端口并转调市场域 facade</p>
 */
public interface CciActivityApi {

    /**
     * 校验活动并返回下单快照
     *
     * @param query 活动ID + 待校验商品铺货行 ID 集 (store_goods 主键)
     * @return 校验结果(活动不存在或不可用时 usable=false); 永不为 null
     */
    CciActivityCheckRes checkAndSnapshot(CciActivityCheckQuery query);
}
