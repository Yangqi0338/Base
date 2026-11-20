package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementActivateRpcReq;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;

/**
 * 账号权益出站端口 (outbound port)
 *
 * <p>购买需要读取当前权益、校验目标等级并激活权益, 统一经账户域 facade</p>
 *
 * @author KC
 */
public interface AccountEntitlementApi {

    /**
     * 按主键查询权益等级
     *
     * @param levelId 等级ID
     * @return 等级信息, 不存在返回 null
     */
    PrivilegeLevelRpcVO level(Long levelId);

    /**
     * 查询当前生效权益
     *
     * @param accountId 账号ID
     * @param client    端
     * @param planType  权益场景
     * @return 生效权益, 无生效权益返回 null
     */
    AccountEntitlementRpcVO current(Long accountId, AccountEnum.Client client, PrivilegeEnum.PlanType planType);

    /**
     * 激活或续费权益
     *
     * @param req 激活命令
     * @return 变更后的权益
     */
    AccountEntitlementRpcVO activate(AccountEntitlementActivateRpcReq req);
}
