package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageFacadeVO;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;

import java.util.List;

/**
 * 通用套餐跨服务出站端口 (outbound port)
 */
public interface VirtualPackageApi {

    /**
     * 读取套餐购买快照
     *
     * @param packageId 套餐主键
     * @return 套餐快照
     */
    VirtualPackageFacadeVO getPackage(Long packageId);

    /**
     * 按类型查询全部套餐主键
     *
     * @param packageType 套餐类型
     * @return 套餐主键集合
     */
    List<Long> listPackageIds(PackageEnum.Type packageType);
}
