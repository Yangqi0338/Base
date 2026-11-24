package com.newzkl.platform.base.biz.account.facade;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.facade.model.SupplierIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.SupplierRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigOutVO;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;

import java.util.List;

/**
 * @author muc_fang
 * @Description: 
 * @date 
 */
public interface SupplierFacade {

    /**
     * 获取供应商信息
     *
     * @param query 查询条件 (供应商账号ID)
     * @return 供应商信息
     */
    SupplierOutVO getSupplierVO(SupplierIdRpcQuery query);
    /**
     * 批量查询结算配置
     * @param query
     * @return
     */
    List<SettlementConfigOutVO> settlementConfigList(SupplierRpcQuery query);

    Page<SupplierOutVO> supplierPage(SupplierRpcQuery rpcQuery);
}
