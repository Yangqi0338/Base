package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.PackagePurchaseRecordFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PackagePurchaseCountRpcQuery;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PackagePurchaseRecordApi;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code PackagePurchaseRecordApi} 实现
 *
 * @author KC
 */
@Component("marketPackagePurchaseRecordApi")
public class PackagePurchaseRecordApiImpl implements PackagePurchaseRecordApi {

    @RpcReference
    private PackagePurchaseRecordFacade packagePurchaseRecordFacade;

    @Override
    public long countPurchased(Long accountId, AccountEnum.Identity identity, List<Long> packageIds) {
        PackagePurchaseCountRpcQuery query = new PackagePurchaseCountRpcQuery();
        query.setAccountId(accountId);
        query.setIdentity(identity);
        query.setPackageIds(packageIds);
        return packagePurchaseRecordFacade.countPurchased(query);
    }
}
