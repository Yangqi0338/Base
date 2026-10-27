package com.newzkl.platform.base.biz.store.domain.adapt.api;

import java.util.List;

/**
 * 用户收藏出站端口
 *
 * @author KC
 */
public interface UserCollectionApi {

    /**
     * 批量设置铺货收藏的有效状态
     *
     * @param storeGoodsIds 铺货记录ID集合, 空列表由实现侧直接忽略
     * @param valid         目标有效状态, true=有效, false=无效
     */
    void validUserCollection(List<Long> storeGoodsIds, Boolean valid);
}
