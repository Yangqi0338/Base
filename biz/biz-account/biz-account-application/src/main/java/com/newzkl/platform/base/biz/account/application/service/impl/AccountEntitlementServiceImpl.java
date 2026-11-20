package com.newzkl.platform.base.biz.account.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.account.application.service.AccountEntitlementService;
import com.newzkl.platform.base.biz.account.domain.adapt.api.PackageInfoApi;
import com.newzkl.platform.base.biz.account.domain.service.AccountEntitlementDomain;
import com.newzkl.platform.base.biz.account.domain.service.LevelDomain;
import com.newzkl.platform.base.biz.account.model.entitlement.res.EntitlementRes;
import com.newzkl.platform.base.biz.account.model.entitlement.vo.EntitlementVO;
import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.res.LevelRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 账号权益查询编排实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class AccountEntitlementServiceImpl implements AccountEntitlementService {

    private final AccountEntitlementDomain entitlementDomain;

    private final LevelDomain levelDomain;

    private final PackageInfoApi packageInfoApi;

    @Override
    public EntitlementRes current(Long accountId, AccountEnum.Client client, PrivilegeEnum.PlanType planType) {
        EntitlementVO entitlement = entitlementDomain.current(accountId, client, planType);
        if (entitlement == null) {
            return null;
        }
        EntitlementRes res = TransferUtils.transfer(entitlement, EntitlementRes::new);
        LevelQuery levelQuery = new LevelQuery();
        levelQuery.setId(entitlement.getLevelId());
        LevelRes level = CollUtil.getFirst(levelDomain.list(levelQuery));
        if (level != null) {
            res.setLevelName(level.getName());
            res.setLevelValue(level.getValue());
        }
        res.setPackageName(packageInfoApi.packageName(entitlement.getPackageId()));
        return res;
    }
}
