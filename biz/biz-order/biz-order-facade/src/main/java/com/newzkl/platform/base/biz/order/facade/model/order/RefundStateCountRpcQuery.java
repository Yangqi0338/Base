package com.newzkl.platform.base.biz.order.facade.model.order;

import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.Collection;

/**
 * 退款状态计数 RPC 查询
 *
 * <p>按归属渠道商对指定退款状态批量计数</p>
 *
 * @author KC
 */
@Data
public class RefundStateCountRpcQuery implements Serializable {

    /**
     * 归属渠道商账号ID
     */
    private Long channelId;

    /**
     * 需计数的退款状态集
     */
    private Collection<RefundEnum.State> refundStates;

    /**
     * 构造退款状态计数 RPC 查询
     *
     * @param channelId    归属渠道商账号ID
     * @param refundStates 需计数的退款状态集
     * @return 退款状态计数 RPC 查询
     */
    public static RefundStateCountRpcQuery of(Long channelId, Collection<RefundEnum.State> refundStates) {
        RefundStateCountRpcQuery param = new RefundStateCountRpcQuery();
        param.setChannelId(channelId);
        param.setRefundStates(refundStates);
        return param;
    }
}
