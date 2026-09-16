package com.newzkl.platform.base.biz.account.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 会员注册事件(新增会员)
 *
 * <p>BI 实时宽表「新增会员」数据来源: 新会员账号创建成功后由 {@code dicount} 端发布。
 * 归属维度 = {@code memberId}(新账号id = 会员id); {@code occurredAt} 由发送端打戳(业务发生时刻)。</p>
 *
 * <p>消费端(plugin-bi)固定写 admin 端宽表, 故负载不携带统计端 client。</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class MemberRegisterEvent implements Serializable {

    /** 新账号id(=会员id, 归属主体) */
    private Long memberId;

    /** 业务真实发生时间(会员注册时刻) */
    private LocalDateTime occurredAt;
}