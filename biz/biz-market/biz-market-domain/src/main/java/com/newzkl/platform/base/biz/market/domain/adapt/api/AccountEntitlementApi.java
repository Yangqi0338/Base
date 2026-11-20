package com.newzkl.platform.base.biz.market.domain.adapt.api;

import com.newzkl.platform.base.biz.market.model.dto.market.AccountEntitlementActivateDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.AccountEntitlementDTO;

/**
 * 账号权益出站端口
 *
 * <p>兑换核销复用账号权益激活规则, 经账户域契约调用, 不直连账户域</p>
 */
public interface AccountEntitlementApi {

    /**
     * 激活或续费权益
     *
     * @param req 激活命令
     * @return 变更后的权益
     */
    AccountEntitlementDTO activate(AccountEntitlementActivateDTO req);
}
