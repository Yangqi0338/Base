package com.newzkl.platform.base.biz.order.domain.service;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.dto.RefundOperationRecordDTO;
import com.newzkl.platform.base.biz.order.model.req.ApplyPlatformCommand;
import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.req.query.RefundOperationRecordQuery;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.order.model.res.RefundAuditRes;
import com.newzkl.platform.base.biz.order.model.res.RefundCreateRes;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;

import java.util.List;

/**
* 售后单
* @author fang
*/
public interface RefundDomain {

    /**
     * 创建
     * @param refundCommand
     * @param orderRes
     * @return
     */
    RefundCreateRes refundCreate(RefundCommand refundCommand, OrderRes orderRes);
    /**
     * 拒绝售后 api接口用
     * @param refundId
     * @param reason
     * @return
     */
    RefundAuditRes refuseAudit(Long refundId, AccountEnum.Identity identity, String reason);
    /**
     * 同意售后 给平台用
     * @param refundId
     * @return
     */
    RefundAuditRes agreeAuditV2(Long refundId, AccountEnum.Identity identity);
    /**
     * 确认收货
     * @param refundId
     */
    RefundAuditRes confirmRefundFreight(Long refundId);
    /**
     * 提交退货物流
     * @param refundFreightVO
     */
    void submitRefundFreight(RefundFreightVO refundFreightVO);
    /**
     * 拒绝收货
     * @param refundId
     */
    void refuseRefundFreight(Long refundId);
    /**
     * 终止售后
     * @param role 角色
     * @param accountId 用户ID
     * @param refundId 售后ID
     */
    void stopAudit(AccountEnum.Identity identity, Long accountId, Long refundId);

    /**
     * 申请平台介入
     * @param applyPlatformCommand 申请参数
     */
    void applyPlatform(ApplyPlatformCommand applyPlatformCommand);

    /**
     * 平台裁决通过(供应商原因)
     *
     * <p>平台介入中 → 退款中, 记录裁决结果与说明; 打款/结算联动/订单收敛由应用层编排</p>
     *
     * @param refundId 售后单ID
     * @param reason   裁决说明, 可空
     * @return 审核结果(refundPass=true, 含本单 SKU 订单号)
     */
    RefundAuditRes platformPass(Long refundId, String reason);

    /**
     * 平台裁决驳回(渠道商原因)
     *
     * <p>平台介入中 → 已拒绝, 理由必填, 释放本单售后中数量; 裁决后不可再次申请介入</p>
     *
     * @param refundId 售后单ID
     * @param reason   驳回理由
     */
    void platformReject(Long refundId, String reason);

    /**
     * 售后单状态变更(CAS)并在命中后发布「售后状态变更」事件
     *
     * <p>售后状态机流转的唯一写入口: 状态落库与状态事件投递绑定在同一个事务里, 只有 CAS 命中
     * (影响行数 &gt; 0)才发事件, 并发/重复流转不会再发出与实际状态不符的消息。后续步骤失败回滚时,
     * 本地消息记录随事务一并回滚 —— 消费端以「本地消息行是否存在」做门禁, 查不到该行即不执行业务,
     * 因此事件不会落到下游; 代价是该消息在 broker 侧会被重投至死信队列, 需按死信告警处置。</p>
     *
     * <p>事件里的订单类型/下单主体账户取自库中当前记录, 调用方无需重复传入。</p>
     *
     * @param refundEdit  状态变更附带字段(外部退款单号/拒绝原因/状态时间/售后扩展信息等), 仅非空字段落库
     * @param refundId    售后单ID
     * @param sourceState 变更前状态(与库中状态不一致时 CAS 不命中, 不更新也不发事件)
     * @param toState     变更后状态
     * @return 实际更新行数; 0 表示状态已被并发流转, 调用方不得再执行后续状态动作
     */
    int updateState(RefundDTO refundEdit, Long refundId, RefundEnum.State sourceState, RefundEnum.State toState);

    /**
     * 售后单状态变更(CAS)并在命中后发布「售后状态变更」事件(无附带字段版本)
     *
     * <p>与 {@link #updateState(RefundDTO, Long, RefundEnum.State, RefundEnum.State)} 同语义,
     * 仅额外回写「变更前状态」到售后单来源订单状态列。</p>
     *
     * @param refundId    售后单ID
     * @param sourceState 变更前状态(与库中状态不一致时 CAS 不命中, 不更新也不发事件)
     * @param toState     变更后状态
     * @return 实际更新行数; 0 表示状态已被并发流转, 调用方不得再执行后续状态动作
     */
    int updateState(Long refundId, RefundEnum.State sourceState, RefundEnum.State toState);

    /**
     * 售后关闭修改订单
     * @param item 售后数据
     */
    void skuOrderEditForRefundClose(List<RefundItemVO> item);

    /**
     * 售后已打款通知
     * @param refundId
     * @param channelId
     */
    void sellAfterRefundNotify(Long refundId, Long channelId, String outRefundId);

	RefundRes refundVO(Long refundId);

    RefundRes refundVoByOrderNo(String orderNo);

    Page<RefundRes> refundPage(RefundQuery refundQuery);

    /**
     * 新增售后操作记录（含领域规则校验）
     * @param entity 领域模型
     * @return 新增后的模型
     */
    Long createRecord(RefundOperationRecordDTO entity);

    /**
     * 按售后单ID查询操作记录列表（按操作时间倒序）
     * @param refundId 售后单ID
     * @return 操作记录列表
     */
    List<RefundOperationRecordVO> listRecordByRefundId(Long refundId);

    /**
     * 分页查询售后操作记录
     * @param query 分页参数
     * @return 分页结果
     */
    Page<RefundOperationRecordVO> recordPage(RefundOperationRecordQuery query);
}
