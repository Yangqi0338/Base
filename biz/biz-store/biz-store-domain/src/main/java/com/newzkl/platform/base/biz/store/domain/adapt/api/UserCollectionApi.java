package com.newzkl.platform.base.biz.store.domain.adapt.api;

import java.util.List;

/**
 * 用户收藏出站端口(biz-store → biz-user)
 *
 * <p>按 biz 间调用规范: 端口落 domain {@code adapt/api}, 实现落 infrastructure
 * {@code adapt/api} 以 {@code @RpcReference} 调对端 {@code InteractionFacade},
 * 单体 ↔ 微服务可切换。</p>
 *
 * <p>用途: 铺货上下架联动收藏有效性 —— 上架置有效、下架(含平台/平台门店下架)置失效。</p>
 *
 * @author KC
 */
public interface UserCollectionApi {

    /**
     * 批量设置铺货收藏的有效状态
     *
     * @param storeGoodsIds 铺货记录ID集合(铺货表主键), 空列表由实现侧直接忽略
     * @param valid         目标有效状态, true=有效, false=无效
     */
    void validUserCollection(List<Long> storeGoodsIds, Boolean valid);
}
