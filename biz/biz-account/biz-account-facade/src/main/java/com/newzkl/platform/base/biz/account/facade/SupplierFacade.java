package com.newzkl.platform.base.biz.account.facade;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.facade.model.SupplierIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.SupplierRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigOutVO;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;

import java.util.List;

/**
 * 供应商 Facade — 调用点保留在 biz-account，实现由 plugin 注入（plugin-platform 对接 biz-supplier，plugin-scm 转发 openapi）
 *
 * @author muc_fang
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
     *
     * @param query 查询条件
     * @return 结算配置列表
     */
    List<SettlementConfigOutVO> settlementConfigList(SupplierRpcQuery query);

    /**
     * 分页查询供应商
     *
     * @param rpcQuery 查询条件
     * @return 供应商分页
     */
    Page<SupplierOutVO> supplierPage(SupplierRpcQuery rpcQuery);
}
