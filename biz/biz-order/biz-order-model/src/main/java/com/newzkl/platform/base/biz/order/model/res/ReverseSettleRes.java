package com.newzkl.platform.base.biz.order.model.res;

import lombok.Data;

/**
 * 反向结算单创建结果
 *
 * <p>{@code existed=true} 表示按 refundId 命中幂等已有行, 本次未重复落库;
 * 此时 {@code reverseWaitSettleId}/{@code settleTimeNode} 为已存在行的值。</p>
 *
 * @author KC
 */
@Data
public class ReverseSettleRes {

    /**
     * 反向待结算行 ID (settle_order_wait.id)
     */
    private Long reverseWaitSettleId;
    /**
     * 结算时间节点 (次日 0 点毫秒时间戳, 由每日结算 job 按 &lt; now 捞取)
     */
    private Long settleTimeNode;
    /**
     * 是否为幂等命中 (已存在, 未新建)
     */
    private boolean existed;

    /**
     * 构造新建结果
     *
     * @param reverseWaitSettleId 反向待结算行 ID
     * @param settleTimeNode      结算时间节点
     * @return 创建结果
     */
    public static ReverseSettleRes created(Long reverseWaitSettleId, Long settleTimeNode) {
        ReverseSettleRes res = new ReverseSettleRes();
        res.setReverseWaitSettleId(reverseWaitSettleId);
        res.setSettleTimeNode(settleTimeNode);
        res.setExisted(false);
        return res;
    }

    /**
     * 构造幂等命中结果
     *
     * @param reverseWaitSettleId 已存在的反向待结算行 ID
     * @param settleTimeNode      已存在的结算时间节点
     * @return 幂等结果
     */
    public static ReverseSettleRes existed(Long reverseWaitSettleId, Long settleTimeNode) {
        ReverseSettleRes res = new ReverseSettleRes();
        res.setReverseWaitSettleId(reverseWaitSettleId);
        res.setSettleTimeNode(settleTimeNode);
        res.setExisted(true);
        return res;
    }
}
