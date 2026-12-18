package com.newzkl.platform.base.biz.account.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 会员数据集存证事件(免费存证)
 *
 * <p>门店新增会员 / 门店会员信息更新时由账户域发布, 经上链节点 handler
 * 回查会员档案组装展示快照与归属渠道商, 负载仅携带事件标识与发生时间</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class MemberDatasetEvent implements Serializable {

    /**
     * 事件标识 (存证业务编号, 注册按会员id / 更新按会员id+时间戳, 重发幂等)
     */
    private String eventId;

    /**
     * 会员id (归属主体, 消费端据此回查档案)
     */
    private Long memberId;

    /**
     * 业务真实发生时间(业务发生时刻)
     */
    private LocalDateTime occurredAt;
}
