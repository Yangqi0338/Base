package com.newzkl.platform.base.biz.auth.domain.adapt.api;

import com.newzkl.platform.base.biz.auth.model.oauth.dto.ServicePackageDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

/**
 * 账号权益出站端口 (auth 域 -> account 域)
 *
 * <p>登录侧在供应商端登录后回填服务套餐状态用, 屏蔽 account 域权益模型</p>
 *
 * @author KC
 */
public interface AccountEntitlementApi {

    /**
     * 查询账号在指定端的生效服务套餐
     *
     * @param accountId 账号ID
     * @param client    端
     * @return 服务套餐信息, 无生效权益返回 null
     */
    ServicePackageDTO servicePackage(Long accountId, AccountEnum.Client client);
}
