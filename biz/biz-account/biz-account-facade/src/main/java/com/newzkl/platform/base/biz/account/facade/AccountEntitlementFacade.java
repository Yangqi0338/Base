package com.newzkl.platform.base.biz.account.facade;

import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementActivateRpcReq;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcVO;

import java.util.List;

/**
 * 账号权益契约 (inbound provider)
 *
 * <p>供购买、兑换与访问门禁复用当前权益状态；查询只返回生效权益</p>
 *
 * @author KC
 */
public interface AccountEntitlementFacade {

    /**
     * 激活、续费或升级权益
     *
     * @param req 激活命令
     * @return 变更后的权益
     */
    AccountEntitlementRpcVO activate(AccountEntitlementActivateRpcReq req);

    /**
     * 查询当前生效权益
     *
     * @param query 账号 + 端 + 权益场景
     * @return 生效权益, 无生效权益返回 null
     */
    AccountEntitlementRpcVO current(AccountEntitlementRpcQuery query);

    /**
     * 查询账号在指定端下的全部生效权益
     *
     * @param query 账号 + 端
     * @return 生效权益列表, 无数据返回空集合
     */
    List<AccountEntitlementRpcVO> currentList(AccountEntitlementListRpcQuery query);
}
