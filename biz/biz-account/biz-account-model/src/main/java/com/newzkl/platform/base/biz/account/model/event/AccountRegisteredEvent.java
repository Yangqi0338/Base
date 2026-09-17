package com.newzkl.platform.base.biz.account.model.event;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 账号注册成功事件(入驻)
 *
 * <p>BI 实时宽表数据来源(会员/商户统一出口): 账号创建成功后由账户域发布, 消费端按 {@code identity}
 * 分流 —— 会员计入「新增会员」, 商户类身份计入「本月新入驻」。{@code accountId} 为归属主体(新账号id),
 * {@code occurredAt} 由发送端打戳(业务发生时刻)。</p>
 *
 * <p>消费端(plugin-bi)固定写 admin 端宽表, 故负载不携带统计端 client。</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AccountRegisteredEvent implements Serializable {

    /** 新账号id(归属主体) */
    private Long accountId;

    /** 注册身份(会员/供应商/渠道商/服务商/脉脉通渠道商, 消费端据此分流) */
    private AccountEnum.Identity identity;

    /** 业务真实发生时间(账号注册时刻) */
    private LocalDateTime occurredAt;
}