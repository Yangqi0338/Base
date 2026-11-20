package com.newzkl.platform.base.biz.account.domain.service;

import com.newzkl.platform.base.biz.account.model.entitlement.req.EntitlementActivateReq;
import com.newzkl.platform.base.biz.account.model.entitlement.vo.EntitlementVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;

import java.util.List;

/**
 * 账号权益领域服务
 *
 * @author KC
 */
public interface AccountEntitlementDomain {

    /**
     * 激活、续费或升级权益
     *
     * <p>无权益或已到期时重置激活; 同等级续费顺延到期时间; 更高等级立即升级且到期时间不变;
     * 更低等级拒绝</p>
     *
     * @param req 激活入参
     * @return 变更后的权益视图
     */
    EntitlementVO activate(EntitlementActivateReq req);

    /**
     * 查询当前生效权益
     *
     * @param accountId 账号ID
     * @param client    端
     * @param planType  权益场景
     * @return 生效权益, 无生效权益返回 null
     */
    EntitlementVO current(Long accountId, AccountEnum.Client client, PrivilegeEnum.PlanType planType);

    /**
     * 查询账号在指定端下的全部生效权益
     *
     * @param accountId 账号ID
     * @param client    端
     * @return 生效权益列表, 无数据返回空集合
     */
    List<EntitlementVO> currentList(Long accountId, AccountEnum.Client client);

    /**
     * 把已过期的生效权益刷为已过期
     *
     * @return 更新行数
     */
    int expire();
}
