package com.newzkl.platform.base.biz.market.application;

import com.newzkl.platform.base.biz.market.domain.market.VirtualPackageDomain;
import com.newzkl.platform.base.biz.market.facade.VirtualPackageFacade;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageFacadeVO;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageTypeRpcQuery;
import com.newzkl.platform.base.biz.market.model.dto.market.VirtualPackageDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 通用套餐域对外契约实现（inbound provider）
 */
@Service
@RequiredArgsConstructor
public class VirtualPackageProvider implements VirtualPackageFacade {

    private final VirtualPackageDomain virtualPackageDomain;

    @Override
    public VirtualPackageFacadeVO getPackage(VirtualPackageRpcQuery query) {
        VirtualPackageDTO packageDTO = virtualPackageDomain.get(query.getPackageId());
        return TransferUtils.transfer(packageDTO, VirtualPackageFacadeVO::new);
    }

    @Override
    public List<Long> listPackageIds(VirtualPackageTypeRpcQuery query) {
        return virtualPackageDomain.listPackageIds(query.getPackageType());
    }
}
