package com.newzkl.platform.base.biz.order.application.rpc;

import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.facade.OrderEvidenceFacade;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderEvidenceRpcReq;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 订单存证回写 RPC 门面实现
 *
 * <p>委托本域 {@code OrderRepository#markEvidence} 定点回填, 零业务逻辑; 订单不存在时
 * 条件更新命中 0 行静默跳过。Base 当前为单体, 与消费方 plugin-blockchain 同上下文,
 * {@code @RpcReference} 直调即本地调用</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderEvidenceFacadeImpl implements OrderEvidenceFacade {

    private final OrderRepository orderRepository;

    @Override
    public void markEvidence(OrderEvidenceRpcReq req) {
        State state = State.getByCode(req.getEvidenceState());
        if (state == null) {
            log.warn("订单存证回写状态码非法, 跳过回写, orderId : {}, evidenceState : {}",
                    req.getOrderId(), req.getEvidenceState());
            return;
        }
        orderRepository.markEvidence(req.getOrderId(), state, req.getEvidenceNo(), req.getChainTxHash());
    }
}
