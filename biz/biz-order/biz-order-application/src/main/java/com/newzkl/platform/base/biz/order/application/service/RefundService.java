package com.newzkl.platform.base.biz.order.application.service;


import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

/**
 * @author muc_fang
 * @Description:
 * @date 2023/12/811:16
 */
public interface RefundService {
    /**
     * 售后单创建
     * @param refundCommand
     * @return
     */
    Long refundCreateApi(RefundCommand refundCommand);

    /**
     * 售后单创建
     * @param refundCommand
     * @return
     */
    Long refundCreate(RefundCommand refundCommand);

    /**
     * 售后审核(渠道商/供应商统一入口, 按身份分流)
     *
     * @param identity 审核方身份(定时任务无登录态, 显式传入; web 端点由 token 取)
     * @param refundId 售后单id
     * @param orderNo  交易单号(与 refundId 二选一)
     * @param execute  审核操作 0 拒绝 1 通过
     * @param reason   拒绝原因
     * @param isAudit  是否系统超时自动审核
     */
    void audit(AccountEnum.Identity identity, Long refundId, String orderNo, CommonEnum.YesOrNo execute, String reason, boolean isAudit);

    void supplierConfirmRefundFreight(Long refundId);

    /**
     * 售后退款结果查询
     *
     * <p>汇付退款受理为处理中时, 查询实际退款结果; 仅查询到成功才推进售后完成
     * (打款通知 / 结算联动 / 订单收敛), 未终态或失败保持退款中
     *
     * @param refundId 售后单ID
     */
    void refundQuery(Long refundId);

    /**
     * 平台介入裁决
     *
     * <p>通过: 平台介入中 → 退款中, 复用供应商审核通过的打款链 (C 端退款 + 渠道商毛利返还 + 结算联动 + 订单收敛);
     * 驳回: 平台介入中 → 已拒绝, 理由必填, 释放售后中数量</p>
     *
     * @param refundId 售后单ID
     * @param pass     true=通过(供应商原因) false=驳回(渠道商原因)
     * @param reason   裁决说明, 驳回时必填
     */
    void platformAudit(Long refundId, boolean pass, String reason);
}
