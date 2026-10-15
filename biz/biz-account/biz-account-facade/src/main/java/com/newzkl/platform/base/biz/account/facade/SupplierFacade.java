package com.newzkl.platform.base.biz.account.facade;


import com.newzkl.platform.base.biz.account.facade.model.SupplierIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.SupplierRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigOutVO;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;

import java.util.List;

/**
 * @author muc_fang
 * @Description: 供应商
 * @date 2023/8/310:34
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

}
