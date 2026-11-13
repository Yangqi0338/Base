package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.VirtualPackageApi;
import com.newzkl.platform.base.biz.market.facade.VirtualPackageFacade;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageFacadeVO;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageTypeRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 通用套餐出站端口实现
 *
 * <p>经市场域 {@link VirtualPackageFacade}(基础层实现) 读取套餐快照与类型套餐集合</p>
 */
@Component("financeVirtualPackageApi")
public class VirtualPackageApiImpl implements VirtualPackageApi {

    @RpcReference
    private VirtualPackageFacade virtualPackageFacade;

    @Override
    public VirtualPackageFacadeVO getPackage(Long packageId) {
        VirtualPackageRpcQuery query = new VirtualPackageRpcQuery();
        query.setPackageId(packageId);
        return virtualPackageFacade.getPackage(query);
    }

    @Override
    public List<Long> listPackageIds(PackageEnum.Type packageType) {
        VirtualPackageTypeRpcQuery query = new VirtualPackageTypeRpcQuery();
        query.setPackageType(packageType);
        return virtualPackageFacade.listPackageIds(query);
    }
}
