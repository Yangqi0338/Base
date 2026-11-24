package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.facade.SupplierFacade;
import com.newzkl.platform.base.biz.account.facade.model.SupplierIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.SupplierRpcQuery;
import com.newzkl.platform.base.biz.market.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

/**
 * 供应商出站端口实现
 */
@Component("marketSupplierApi")
public class SupplierApiImpl implements SupplierApi {

    @RpcReference
    private SupplierFacade supplierFacade;

    @Override
    public SupplierOutVO supplier(Long supplierId) {
        if (supplierId == null) {
            return null;
        }
        return supplierFacade.getSupplierVO(SupplierIdRpcQuery.of(supplierId));
    }

    @Override
    public Page<SupplierOutVO> supplierPage(MarketRelationQuery query) {
        SupplierRpcQuery rpcQuery = new SupplierRpcQuery();
        rpcQuery.reset(query);
        rpcQuery.setIdList(query.getTargetIdList());
        rpcQuery.setUsername(query.getUserName());
        return supplierFacade.supplierPage(rpcQuery);
    }
}
