package com.newzkl.platform.base.biz.account.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.EntitlementEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

import java.time.LocalDateTime;

/**
 * 账号权益(account_entitlement)持久化对象
 *
 * <p>一个账号在一个端、一个权益场景只保留一条当前权益; 激活时保存套餐名称快照,
 * 等级名称与套餐配置实时读取</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        // 当前权益唯一键, 逻辑删除置 NULL 以便重建
        @TableIndex(name = "uk_account_client_plan", type = IndexTypeEnum.UNIQUE,
                fields = {"accountId", "client", "planType", "delFlag"}),
        // 过期任务按状态 + 到期时间扫描
        @TableIndex(name = "state_end_time", fields = {"state", "endTime"})
})
public class AccountEntitlementDO extends BaseDO {

    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 端
     */
    private AccountEnum.Client client;

    /**
     * 权益场景
     */
    private PrivilegeEnum.PlanType planType;

    /**
     * 权益名称
     * @ext 激活时套餐名称快照
     */
    private String entitlementName;

    /**
     * 等级ID
     */
    private Long levelId;

    /**
     * 套餐ID
     */
    private Long packageId;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;

    /**
     * 到期时间
     */
    private LocalDateTime endTime;

    /**
     * 权益状态
     */
    private EntitlementEnum.State state;

    /**
     * 最近一次支付单号
     * @ext 兑换码核销时为空
     */
    private String orderNo;
}
