package com.newzkl.platform.base.biz.account.domain.adapt.api;

/**
 * 套餐信息出站端口
 *
 * <p>权益展示需要套餐名称, 由基础设施层经市场域 facade 获取</p>
 *
 * @author KC
 */
public interface PackageInfoApi {

    /**
     * 查询套餐名称
     *
     * @param packageId 套餐ID
     * @return 套餐名称
     */
    String packageName(Long packageId);
}
