package com.newzkl.platform.base.biz.market.facade;

import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageFacadeVO;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageTypeRpcQuery;

import java.util.List;

/**
 * 通用套餐域对外契约（inbound provider）
 */
public interface VirtualPackageFacade {

    /**
     * 读取套餐购买快照
     *
     * @param query 套餐主键查询
     * @return 套餐快照, 不存在时抛「套餐不存在」
     */
    VirtualPackageFacadeVO getPackage(VirtualPackageRpcQuery query);

    /**
     * 按类型查询全部套餐主键
     *
     * <p>账号+类型限购统计使用, 包含停用套餐</p>
     *
     * @param query 类型查询
     * @return 套餐主键集合
     */
    List<Long> listPackageIds(VirtualPackageTypeRpcQuery query);
}
