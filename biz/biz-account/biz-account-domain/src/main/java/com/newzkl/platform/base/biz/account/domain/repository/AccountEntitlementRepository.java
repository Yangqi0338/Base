package com.newzkl.platform.base.biz.account.domain.repository;

import com.newzkl.platform.base.biz.account.model.entitlement.vo.EntitlementVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 账号权益仓储端口
 *
 * @author KC
 */
public interface AccountEntitlementRepository {

    /**
     * 按账号 + 端 + 权益场景查询权益行
     *
     * @param accountId 账号ID
     * @param client    端
     * @param planType  权益场景
     * @return 权益视图, 不存在返回 null
     */
    EntitlementVO detail(Long accountId, AccountEnum.Client client, PrivilegeEnum.PlanType planType);

    /**
     * 按账号 + 端查询权益列表
     *
     * @param accountId 账号ID
     * @param client    端
     * @return 权益列表, 无数据返回空集合
     */
    List<EntitlementVO> list(Long accountId, AccountEnum.Client client);

    /**
     * 保存权益 (有 ID 则更新, 无 ID 则新建)
     *
     * @param entitlement 权益视图
     * @return 主键ID
     */
    Long save(EntitlementVO entitlement);

    /**
     * 把已过期的生效权益批量刷为已过期
     *
     * @param now 当前时间
     * @return 更新行数
     */
    int expire(LocalDateTime now);
}
