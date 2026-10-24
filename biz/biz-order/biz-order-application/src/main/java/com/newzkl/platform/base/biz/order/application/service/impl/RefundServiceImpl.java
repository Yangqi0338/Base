package com.newzkl.platform.base.biz.order.application.service.impl;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.application.service.RefundService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.RefundDomain;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.enums.RefundSettleStateEnum;
import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.req.ReverseSettleCommand;
import com.newzkl.platform.base.biz.order.model.res.RefundAuditRes;
import com.newzkl.platform.base.biz.order.model.res.RefundCreateRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.RefundItemVO;
import com.newzkl.platform.base.biz.order.model.vo.RefundSettleStateVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.MemberRefundRes;
import com.newzkl.platform.base.common.ddd.facade.SellAfterRefundQueryReq;
import com.newzkl.platform.base.common.ddd.facade.SellAfterRefundReq;
import com.newzkl.platform.base.common.ddd.model.constant.OrderErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.RefundErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;

/**
 * @author muc_fang
 * @Description:
 * @date 2023/12/811:16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefundServiceImpl implements RefundService {

    private final OrderDomain orderDomain;
    private final RefundDomain refundDomain;
    private final PayApi balancePayApi;
    private final LocalMessageApi localMessageApi;
    private final QueryService queryService;
    private final SettleDomain settleDomain;
    private final RefundRepository refundRepository;

    @Override
    public Long refundCreateApi(RefundCommand refundCommand) {
        if (StrUtil.isNotBlank(refundCommand.getRemark()) && refundCommand.getRemark().length() > 300) {
            ThrowsException.exception(BaseErrorCode.PARAM, "售后单备注不能超过300字！");
        }
        //查询订单
        OrderRes orderRes = queryService.orderAggVO(refundCommand.getOrderNo());
        //售后单创建
        RefundCreateRes refundCreateRes = refundDomain.refundCreate(refundCommand, orderRes);
        RefundDTO refund = refundCreateRes.getRefund();
        // 发送协商记录
        localMessageApi.sendRefundOperationRecord(refund, RefundEnum.State.CHANNEL_WAIT, RefundEnum.State.CHANNEL_WAIT, RefundEnum.RefundOperateTypeEnum.LAUNCH_REFUND);
//        refundOperationRecordRPC.setOperationType(Tag.OperationType.CREATE);
        //如果是派发中订单, 售后自动通过
        if (OrderEnum.State.SENDING == orderRes.getOrderState()) {
            audit(AccountEnum.Identity.SUPPLIER, refundCreateRes.getRefundId(), null, CommonEnum.YesOrNo.YES, null, false);
        }
        return refundCreateRes.getRefundId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long refundCreate(RefundCommand refundCommand) {
        if (StrUtil.isNotBlank(refundCommand.getRemark()) && refundCommand.getRemark().length() > 300) {
            ThrowsException.exception(BaseErrorCode.PARAM, "售后单备注不能超过300字！");
        }
        //查询订单
        OrderRes orderRes = queryService.orderAggVO(refundCommand.getOrderNo());
        if (Objects.isNull(orderRes)) {
            ThrowsException.exception(OrderErrorCode.NOT_EXISTS, "订单不存在！");
        }
        if (refundCommand.getRefundType() == RefundEnum.RefundType.MONEY) {
            Set<OrderEnum.State> moneyOrderStates = OrderEnum.State.getMoneyOrderStates();
            if (!moneyOrderStates.contains(orderRes.getOrderState())) {
                ThrowsException.exception(BaseErrorCode.CUSTOM, "当前状态不能发起仅退款！");
            }
        } else if (refundCommand.getRefundType() == RefundEnum.RefundType.MONEY_GOODS) {
            Set<OrderEnum.State> moneyGoodsOrderStates = OrderEnum.State.getMoneyGoodsOrderStates();
            if (!moneyGoodsOrderStates.contains(orderRes.getOrderState())) {
                ThrowsException.exception(BaseErrorCode.CUSTOM, "当前状态不能发起退货退款！");
            }
        } else {
            ThrowsException.exception(OrderErrorCode.REFUND_FAIL, "售后单类型错误！");
        }
        //售后单创建
        RefundCreateRes refundCreateRes = refundDomain.refundCreate(refundCommand, orderRes);
        RefundDTO refund = refundCreateRes.getRefund();
        // 发送协商记录
        localMessageApi.sendRefundOperationRecord(refund, RefundEnum.State.CHANNEL_WAIT, RefundEnum.State.CHANNEL_WAIT, RefundEnum.RefundOperateTypeEnum.LAUNCH_REFUND);
//        refundOperationRecordRPC.setOperationType(Tag.OperationType.CREATE);
        //如果是派发中订单, 售后自动通过
        if (OrderEnum.State.SENDING == orderRes.getOrderState()) {
            audit(AccountEnum.Identity.SUPPLIER, refundCreateRes.getRefundId(), null, CommonEnum.YesOrNo.YES, null, false);
        }
        return refundCreateRes.getRefundId();
    }

    @Override
    public void audit(AccountEnum.Identity identity, Long refundId, String orderNo, CommonEnum.YesOrNo execute, String reason, boolean isAudit) {
        if (refundId == null && StrUtil.isBlank(orderNo)) {
            ThrowsException.exception(BaseErrorCode.PARAM, "售后单id和交易单号不能都为空！");
        }
        RefundDTO refund = null;
        if (refundId == null) {
            refund = refundRepository.refundByOrderNo(orderNo);
        } else {
            refund = refundRepository.refund(refundId);
        }
        if (Objects.isNull(refund)) {
            ThrowsException.exception(BaseErrorCode.PARAM, "售后单不存在！");
        }
        refundId = refund.getId();
        //审核
        RefundAuditRes refundAuditRes = null;
        if (CommonEnum.YesOrNo.YES == execute) {
            refundAuditRes = refundDomain.agreeAuditV2(refundId, identity);
            RefundEnum.RefundOperateTypeEnum refundOperateTypeEnum = AccountEnum.Identity.SUPPLIER == identity
                    ? (isAudit ? RefundEnum.RefundOperateTypeEnum.SUPPLIER_TIMEOUT_AGREE : RefundEnum.RefundOperateTypeEnum.SUPPLIER_AGREE)
                    : (isAudit ? RefundEnum.RefundOperateTypeEnum.CHANNEL_TIMEOUT_AGREE : RefundEnum.RefundOperateTypeEnum.CHANNEL_AGREE);
            localMessageApi.sendRefundOperationRecord(refundAuditRes.getRefund(), refund.getRefundState(), refundAuditRes.getNextState(), refundOperateTypeEnum);
        } else {
            refundAuditRes = refundDomain.refuseAudit(refundId, identity, reason);
            RefundEnum.RefundOperateTypeEnum refuseOperateTypeEnum = AccountEnum.Identity.SUPPLIER == identity
                    ? RefundEnum.RefundOperateTypeEnum.SUPPLIER_REFUSE
                    : RefundEnum.RefundOperateTypeEnum.CHANNEL_REFUSE;
            localMessageApi.sendRefundOperationRecord(refundAuditRes.getRefund(), refund.getRefundState(), refundAuditRes.getNextState(), refuseOperateTypeEnum);
        }

        //售后通过处理
        if (refundAuditRes.isRefundPass()) {
            if (AccountEnum.Identity.SUPPLIER == identity) {
                //供应商审核通过: 渠道商订单-供货商品打款
                doRefundPassForChannel(refundAuditRes);
            } else {
                //渠道商审核通过: C端订单-供货商品
                if (null == refundAuditRes.getRefund().getPlatformType()) {
                    doRefundPassForMemberAndSelection(refundAuditRes);
                } else {
                    ThrowsException.exception(RefundErrorCode.OUTER_ORDER_SENDING_CANNOT);
                }
            }
            RefundEnum.RefundOperateTypeEnum refundOperateTypeEnum = isAudit ? RefundEnum.RefundOperateTypeEnum.REFUND_MONEY_TIMEOUT_SUCCESS : RefundEnum.RefundOperateTypeEnum.REFUND_MONEY_SUCCESS;
            localMessageApi.sendRefundOperationRecord(refundAuditRes.getRefund(), refundAuditRes.getNextState(), RefundEnum.State.SUCCESS, refundOperateTypeEnum);
        }
    }

    /**
     * 售后通过: 渠道商订单-供货商品
     *
     * @param refundAuditRes
     */
    public void doRefundPassForChannel(RefundAuditRes refundAuditRes) {
        //售后打款
        SellAfterRefundReq sellAfterRefundReq = new SellAfterRefundReq();
        RefundDTO refund = refundAuditRes.getRefund();
        sellAfterRefundReq.setAccountId(refund.getChannelId());
        sellAfterRefundReq.setRefundAmount(refund.getRefundAmount());
        sellAfterRefundReq.setServiceAmount(refund.getServiceAmount());
        // 渠道商按毛利返还 (A3 签字口径), 服务费不退
        sellAfterRefundReq.setMarginAmount(refund.getChannelMarginAmount());
        sellAfterRefundReq.setSellAfterOrderNo(refund.getCode());
        sellAfterRefundReq.setOrderNo(refund.getOrderNo());
        MemberRefundRes memberRefundRes = balancePayApi.sellAfterRefund(sellAfterRefundReq);
        if (StrUtil.isNotBlank(memberRefundRes.getRefundWarnMsg())) {
            throw new PlatformException(OrderErrorCode.REFUND_FAIL, memberRefundRes.getRefundWarnMsg());
        }
        if (HuifuEnum.HuiFuResState.P == memberRefundRes.getRefundState()) {
            markRefundProcessing(refund, memberRefundRes);
            return;
        }
        completeRefund(refund, memberRefundRes.getThirdTradeNo());
        //售后完成消息(occurredAt=退款通过时刻, 供 BI 宽表 eventTime 使用)
        localMessageApi.sendRefundPassMessage(refund, LocalDateTime.now());
    }

    /**
     * 售后通过:C端订单-供货商品
     *
     * @param refundAuditRes
     */
    public void doRefundPassForMemberAndSelection(RefundAuditRes refundAuditRes) {
        //C端打款
        SellAfterRefundReq sellAfterRefundReq = new SellAfterRefundReq();
        RefundDTO refund = refundAuditRes.getRefund();
        sellAfterRefundReq.setAccountId(refund.getChannelId());
        sellAfterRefundReq.setRefundAmount(refund.getRefundAmount());
        sellAfterRefundReq.setServiceAmount(refund.getServiceAmount());
        // 渠道商按毛利返还 (A3 签字口径), 服务费不退
        sellAfterRefundReq.setMarginAmount(refund.getChannelMarginAmount());
        sellAfterRefundReq.setSellAfterOrderNo(refund.getCode());
        sellAfterRefundReq.setOrderNo(refund.getOrderNo());
        MemberRefundRes memberRefundRes = balancePayApi.sellAfterRefund(sellAfterRefundReq);
        if (StrUtil.isNotBlank(memberRefundRes.getRefundWarnMsg())) {
            throw new PlatformException(OrderErrorCode.REFUND_FAIL, memberRefundRes.getRefundWarnMsg());
        }
        if (HuifuEnum.HuiFuResState.P == memberRefundRes.getRefundState()) {
            markRefundProcessing(refund, memberRefundRes);
            return;
        }
        completeRefund(refund, memberRefundRes.getThirdTradeNo());
    }

    /**
     * 汇付退款处理中: 落三方退款单号, 售后保持退款中, 由退款查询任务推进后续
     *
     * @param refund          售后单
     * @param memberRefundRes 汇付退款受理结果
     */
    private void markRefundProcessing(RefundDTO refund, MemberRefundRes memberRefundRes) {
        RefundDTO refundEdit = new RefundDTO();
        refundEdit.setId(refund.getId());
        refundEdit.setOutRefundId(memberRefundRes.getThirdTradeNo());
        refundRepository.refundUpdate(refundEdit);
        log.info("汇付退款处理中, 待查询退款结果 refundId={} thirdTradeNo={}",
                refund.getId(), memberRefundRes.getThirdTradeNo());
    }

    /**
     * 退款成功后的售后收尾
     *
     * <p>售后单置完成并回写三方退款单号 (CAS 命中才发状态事件) → 供应商结算联动 → SKU/主单售后收敛
     *
     * @param refund       售后单
     * @param thirdTradeNo 三方退款单号
     */
    private void completeRefund(RefundDTO refund, String thirdTradeNo) {
        //售后已打款通知
        refundDomain.sellAfterRefundNotify(refund.getId(), refund.getChannelId(), thirdTradeNo);
        // 退款成功后联动供应商结算: 无单不动作 / 待结算撤销 / 已结算生成次日反向单
        handleSettleOnRefundPass(refund);
        //SKU订单售后通过通知订单: 统一改 SKU/主单状态并投 order/sku 状态事件
        if (ObjectUtil.isNotEmpty(refund.getItem())) {
            orderDomain.orderRefundUpdateState(refund.getOrderNo(), refund.getItem());
        }
    }

    /**
     * 售后通过后联动供应商结算
     *
     * <p>按 07 签字口径分三支: 无结算单不动作; 待结算撤销待结算行 (提前终止);
     * 已结算生成次日反向结算单。失败只记日志, 不回滚已完成的 C 端退款,
     * 由对账/补偿任务按 refundId 幂等重放。</p>
     *
     * @param refund 已通过打款的售后单
     */
    private void handleSettleOnRefundPass(RefundDTO refund) {
        if (refund == null || ObjectUtil.isEmpty(refund.getItem())) {
            return;
        }
        for (RefundItemVO item : refund.getItem()) {
            if (item == null || item.getSkuId() == null) {
                continue;
            }
            try {
                RefundSettleStateVO settleState = settleDomain.queryRefundSettleState(refund.getOrderNo(), item.getSkuId());
                if (settleState == null || settleState.getState() == null) {
                    continue;
                }
                if (RefundSettleStateEnum.WAIT_SETTLE == settleState.getState()) {
                    settleDomain.revokeWaitSettle(refund.getOrderNo(), item.getSkuId());
                    log.info("售后退款联动结算-撤销待结算 refundId={} skuId={}", refund.getId(), item.getSkuId());
                } else if (RefundSettleStateEnum.SETTLED == settleState.getState()) {
                    createReverseSettle(refund, item, settleState);
                }
            } catch (Exception e) {
                log.error("售后退款联动结算失败, 待补偿重放 refundId={}, skuId={}", refund.getId(), item.getSkuId(), e);
            }
        }
    }

    /**
     * 已结算售后退款生成次日反向结算单
     *
     * @param refund      售后单
     * @param item        售后明细 (含供应商反向金额)
     * @param settleState 结算状态 (含原结算单 ID)
     */
    private void createReverseSettle(RefundDTO refund, RefundItemVO item, RefundSettleStateVO settleState) {
        Money reverseAmount = item.getSupplierReverseAmount();
        if (refund.getSupplierId() == null || reverseAmount == null || !reverseAmount.greaterThanZero()) {
            log.warn("售后退款跳过反向结算 refundId={} skuId={} supplierId={} reverseAmount={}",
                    refund.getId(), item.getSkuId(), refund.getSupplierId(), reverseAmount);
            return;
        }
        ReverseSettleCommand command = new ReverseSettleCommand();
        command.setOrderNo(refund.getOrderNo());
        command.setSupplierId(refund.getSupplierId());
        command.setSpuId(item.getSpuId());
        command.setSkuId(item.getSkuId());
        command.setSkuCount(item.getCount());
        command.setRefundId(refund.getId());
        command.setRefundState(RefundEnum.State.SUCCESS);
        command.setReverseAmount(reverseAmount);
        command.setSourceSettleRecordId(settleState.getSettleRecordId());
        settleDomain.createReverseSettle(command);
        log.info("售后退款联动结算-生成反向结算单 refundId={} skuId={} amount={} sourceRecordId={}",
                refund.getId(), item.getSkuId(), reverseAmount, settleState.getSettleRecordId());
    }

    @Override
    // TODO[#171-seata] 原 Seata @GlobalTransactional 降级为本地事务(Base 未接 Seata); 供应商确认退货运费编排走单体本地事务, 待 Seata 装配后恢复分布式全局事务
    @Transactional(rollbackFor = Exception.class)
    public void supplierConfirmRefundFreight(Long refundId) {
        //确认收货
        RefundAuditRes refundAuditRes = refundDomain.confirmRefundFreight(refundId);
        //售后通过处理
        if (refundAuditRes.isRefundPass()) {
            doRefundPassForChannel(refundAuditRes);
        }
        RefundDTO refund = refundAuditRes.getRefund();
        localMessageApi.sendRefundOperationRecord(refund, RefundEnum.State.RECEIVE_WAIT, refund.getRefundState(), RefundEnum.RefundOperateTypeEnum.SUPPLIER_CONFIRM_RECEIPT);
    }

    @Override
    public void refundQuery(Long refundId) {
        RefundDTO refund = refundRepository.refund(refundId);
        if (Objects.isNull(refund) || RefundEnum.State.MONEY_ING != refund.getRefundState()) {
            return;
        }
        if (StrUtil.isBlank(refund.getOutRefundId())) {
            log.warn("售后退款缺少三方退款单号, 无法查询退款结果 refundId={}", refundId);
            return;
        }
        SellAfterRefundQueryReq queryReq = new SellAfterRefundQueryReq();
        queryReq.setThirdTradeNo(refund.getOutRefundId());
        MemberRefundRes queryRes = balancePayApi.sellAfterRefundQuery(queryReq);
        if (HuifuEnum.HuiFuResState.F == queryRes.getRefundState()) {
            // 退款失败保持退款中, 待人工核对处理
            log.error("汇付退款失败, 售后单保持退款中 refundId={} msg={}", refundId, queryRes.getRefundWarnMsg());
            return;
        }
        if (HuifuEnum.HuiFuResState.S != queryRes.getRefundState()) {
            return;
        }
        completeRefund(refund, refund.getOutRefundId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void platformAudit(Long refundId, boolean pass, String reason) {
        if (!pass) {
            refundDomain.platformReject(refundId, reason);
            return;
        }
        RefundAuditRes refundAuditRes = refundDomain.platformPass(refundId, reason);
        doRefundPassForChannel(refundAuditRes);
        localMessageApi.sendRefundOperationRecord(refundAuditRes.getRefund(), RefundEnum.State.MONEY_ING,
                RefundEnum.State.SUCCESS, RefundEnum.RefundOperateTypeEnum.REFUND_MONEY_SUCCESS);
    }
}
