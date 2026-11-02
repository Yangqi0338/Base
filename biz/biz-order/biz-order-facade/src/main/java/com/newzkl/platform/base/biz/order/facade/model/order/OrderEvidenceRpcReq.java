package com.newzkl.platform.base.biz.order.facade.model.order;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 订单存证回写 RPC 入参
 *
 * <p>上链成功后冗余回交易单行的三要素: 回写状态/存证编号/链上交易 hash</p>
 */
@Data
public class OrderEvidenceRpcReq implements Serializable {

    /**
     * 交易单主键
     */
    @NotNull(message = "交易单主键不能为空")
    private Long orderId;

    /**
     * 存证状态码 (block_evidence.evidence_state 口径, 2已上链/5已核验)
     */
    @NotNull(message = "存证状态码不能为空")
    private Integer evidenceState;

    /**
     * 存证编号
     */
    @NotNull(message = "存证编号不能为空")
    private String evidenceNo;

    /**
     * 链上交易 hash (伪存证阶段可为 null)
     */
    private String chainTxHash;

    /**
     * 构造订单存证回写 RPC 入参
     *
     * @param orderId       交易单主键
     * @param evidenceState 存证状态码
     * @param evidenceNo    存证编号
     * @param chainTxHash   链上交易 hash
     * @return 订单存证回写 RPC 入参
     */
    public static OrderEvidenceRpcReq of(Long orderId, Integer evidenceState, String evidenceNo, String chainTxHash) {
        OrderEvidenceRpcReq req = new OrderEvidenceRpcReq();
        req.setOrderId(orderId);
        req.setEvidenceState(evidenceState);
        req.setEvidenceNo(evidenceNo);
        req.setChainTxHash(chainTxHash);
        return req;
    }
}
