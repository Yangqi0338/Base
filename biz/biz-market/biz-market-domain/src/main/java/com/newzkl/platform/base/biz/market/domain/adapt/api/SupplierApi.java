package com.newzkl.platform.base.biz.market.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;

/**
 * 供应商出站端口
 */
public interface SupplierApi {

    /**
     * 查询供应商
     *
     * @param supplierId 供应商账号ID
     * @return 供应商信息，不存在返回 null
     */
    SupplierOutVO supplier(Long supplierId);
}
