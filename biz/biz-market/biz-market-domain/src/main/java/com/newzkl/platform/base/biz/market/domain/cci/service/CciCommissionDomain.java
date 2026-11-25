package com.newzkl.platform.base.biz.market.domain.cci.service;

import com.newzkl.platform.base.biz.market.model.dto.cci.CciCommissionRecordDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;

import java.util.List;

/**
 * CCI 分佣记录领域服务
 *
 * <p>分佣发放为多行原子写, 事务落本领域服务; 唯一索引 (订单 + 代际) 兜底幂等,
 * 重复发放整体回滚由调用方捕获主键冲突处理</p>
 *
 * @author noah
 */
public interface CciCommissionDomain {

    /**
     * 批量落分佣记录 (WAIT_ENTRY)
     *
     * @param records 分佣记录集
     * @return 插入行数
     */
    int saveRecords(List<CciCommissionRecordDTO> records);

    /**
     * 按订单号查分佣记录
     *
     * @param orderNo 订单号
     * @return 分佣记录集, 无记录返回空集
     */
    List<CciCommissionRecordDTO> listByOrderNo(String orderNo);

    /**
     * 分佣记录状态流转为已入账
     *
     * @param ids 分佣记录行 ID 集
     * @return 更新行数
     */
    int markEntered(List<Long> ids);

    /**
     * 分佣发放 (结算节点匹配后的发放入口, 由 {@link #grantCommissionsForNode} 调度)
     *
     * <p>按订单取分佣基础信息, activityId 为空 (普通单) ACK 跳过; 追代读报单人 pidList
     * 链尾 4 段 (generation 1-4), 0 = 报单人本人; 奖励配置读活动缓存聚合。
     * 幂等三层: 记录已存在跳过重建、入账按记录编号 bizNo 幂等、总额回填幂等覆盖;
     * 入账失败该条留 WAIT_ENTRY, 下次消费补偿续发</p>
     *
     * @param orderId 订单主键 (支付成功事件携带)
     * @return 生效分佣记录数 (含历史已入账行), 跳过/无奖励返回 0
     */
    int grantCommissions(Long orderId);

    /**
     * 按结算节点触发分佣发放 (各节点 MQ 消费统一入口)
     *
     * <p>取订单分佣基础信息比对快照结算节点: 一致才进入 {@link #grantCommissions(Long)} 发放,
     * 不一致静默跳过 (该订单的发放由其快照节点的消费者负责)。快照节点为空 (存量单)
     * 按 PAY_FINISH 兜底; 普通单 (activityId 空) 由发放链路 ACK 跳过</p>
     *
     * @param orderId 订单主键
     * @param node    本次到达的结算节点
     * @return 生效分佣记录数, 节点不匹配/跳过返回 0
     */
    int grantCommissionsForNode(Long orderId, CciActivityEnum.SettleNode node);

    /**
     * 汇总全部用户待入账 (WAIT_ENTRY) 分佣金额
     *
     * <p>平台钱包汇总「待入账金额」口径: 余额科目 sum balance_amount, CCI 科目 sum cci_amount;
     * 仅开放余额与 CCI 两科目, 其余抛参数异常</p>
     *
     * @param purseType 钱包科目 (BALANCE / CCI)
     * @return 待入账金额合计, 无记录返回 0
     */
    Money sumPendingCommission(PurseEnum.Type purseType);
}
