package com.newzkl.platform.base.biz.finance.application.provider;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.facade.PackagePurchaseRecordFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PackagePurchaseCountRpcQuery;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 套餐购买记录只读契约实现
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class PackagePurchaseRecordProvider implements PackagePurchaseRecordFacade {

    private final PackagePurchaseRecordDomain packagePurchaseRecordDomain;

    @Override
    public long countPurchased(PackagePurchaseCountRpcQuery query) {
        PurseEnum.User accountType = PurseEnum.User.getByRole(query.getIdentity());
        if (query.getAccountId() == null || accountType == null || CollUtil.isEmpty(query.getPackageIds())) {
            return 0L;
        }
        return packagePurchaseRecordDomain.countPurchased(query.getAccountId(), accountType,
                query.getPackageIds());
    }
}
