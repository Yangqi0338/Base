package com.newzkl.platform.base.biz.goods.model.goods.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * SPU 审核事件
 *
 * <p>提交 / 通过 / 拒绝 / 终止四个 tag 共用本负载 动作由 tag 区分
 * 见 GoodsMessageApi#publishSpuAuditSubmit / Pass / Refuse / Stop</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SpuAuditEvent implements Serializable {
    /**
     * 商品ID
     */
    private Long spuId;
    /**
     * 供应商账号(归属主体)
     * @ext 由生产方携带, 供订阅方按主体统计而无需反查商品域
     */
    private Long accountId;
    /**
     * 审核后状态
     * @ext 取值见 AuditEnum.State#getCode: 1 待审核 / 2 通过 / 3 未通过 / 4 终止
     */
    private Integer auditState;
    /**
     * 业务真实发生时间(由生产方携带)
     */
    private LocalDateTime occurredAt;
}
