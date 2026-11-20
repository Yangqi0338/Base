package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.domain.adapt.api.PackageInfoApi;
import com.newzkl.platform.base.biz.market.facade.VirtualPackageFacade;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

/**
 * {@code PackageInfoApi} 实现
 *
 * @author KC
 */
@Component("accountPackageInfoApi")
public class PackageInfoApiImpl implements PackageInfoApi {

    @RpcReference
    private VirtualPackageFacade virtualPackageFacade;

    @Override
    public String packageName(Long packageId) {
        VirtualPackageRpcQuery query = new VirtualPackageRpcQuery();
        query.setPackageId(packageId);
        return virtualPackageFacade.getPackage(query).getPackageName();
    }
}
