package com.newzkl.platform.base.biz.order.model.res;

import lombok.Data;

/**
 * 撤销待结算结果
 *
 * <p>售后通过且"尚未生成结算单"时调用 {@code SettleDomain#revokeWaitSettle}。
 * 返回撤销行数与结算单存在信号, 供调用方决定走"终止待结算"还是"次日反向结算单"分支。</p>
 *
 * @author KC
 */
@Data
public class RevokeWaitSettleRes {

    /**
     * 本次撤销 (逻辑删除) 的待结算行数, 幂等重复调用为 0
     */
    private int revokedCount;
    /**
     * 是否已存在结算单 (存在则不可直接撤销, 需走反向结算单)
     */
    private boolean hasSettleRecord;
    /**
     * 已存在的结算单 ID (hasSettleRecord=true 时有值)
     */
    private Long settleRecordId;
    /**
     * 是否需要生成反向结算单 (等价于 hasSettleRecord)
     */
    private boolean needReverseSettle;
    /**
     * 是否已打款; false 表示未知 (settle_record.pay_state 待 task 09 落地, 当前恒为 false)
     * TODO[90/09]: pay_state 落地后改为读取真实打款状态, 未打款的结算单可作废而非走反向单
     */
    private boolean paid;
    /**
     * 处理说明 (日志/排障用)
     */
    private String message;
}
