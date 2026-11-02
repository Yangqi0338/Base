package com.newzkl.platform.base.biz.order.facade;

import com.newzkl.platform.base.biz.order.facade.model.order.OrderEvidenceRpcReq;

/**
 * 订单存证回写 RPC 门面接口
 *
 * <p>存证上链成功后, 上链侧将链上结果冗余回交易单行; 供 plugin-blockchain 经
 * {@code @RpcReference} 消费, 入参与已有 {@code OrderRepository#markEvidence} 语义对齐</p>
 */
public interface OrderEvidenceFacade {

    /**
     * 回写订单存证信息 (按订单主键定点更新 evidence_state/evidence_no/chain_tx_hash, 订单不存在时静默跳过)
     *
     * @param req 订单存证回写 RPC 入参
     */
    void markEvidence(OrderEvidenceRpcReq req);
}
