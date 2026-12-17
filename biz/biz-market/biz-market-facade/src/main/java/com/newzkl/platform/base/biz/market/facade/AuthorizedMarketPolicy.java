package com.newzkl.platform.base.biz.market.facade;

import java.util.List;

/**
 * 授权市场商品准入规则，由总平台提供
 */
@FunctionalInterface
public interface AuthorizedMarketPolicy {

    /**
     * 校验整批商品的平台复审状态和平台定价
     *
     * @param spuIds 去重后的商品 ID 列表
     */
    void validateAdmission(List<Long> spuIds);
}
