package com.newzkl.platform.base.biz.market.facade;

import com.newzkl.platform.base.biz.market.facade.model.CciCommissionEnteredRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionEnteredRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionGrantRpcReq;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionSumRpcQuery;
import com.newzkl.platform.base.common.core.model.money.Money;

import java.util.List;

/**
 * CCI 分佣记录对外契约
 *
 * <p>供钱包等服务域读分佣记录汇总 (平台钱包汇总「待入账金额」/平台钱包用户列表「累计结算金额」),
 * 并提供支付完成分佣的同步发放入口 (发放幂等, 重复发放按已有记录跳过)</p>
 *
 * @author noah
 */
public interface CciCommissionFacade {

    /**
     * 支付完成分佣发放 (同步)
     *
     * <p>与支付完成事件消费者同一发放口径: 支付完成即预建待入账 (WAIT_ENTRY) 分佣记录,
     * 快照为 PAY_FINISH (含存量空值兜底) 的订单当场续接入账, 其余节点配置留待对应节点事件续发;
     * 幂等, 重复发放按已有记录跳过</p>
     *
     * @param req 发放入参
     * @return 本次发放涉及的分佣记录数 (含跳过), 无奖励/活动缺失返回 0
     */
    int grantCommissions(CciCommissionGrantRpcReq req);

    /**
     * 汇总待入账 (WAIT_ENTRY) 分佣金额
     *
     * <p>余额科目 sum 余额奖励合计, CCI 科目 sum CCI 奖励合计;
     * 仅开放余额与 CCI 两科目, 其余拒绝;
     * accountId 为空时为全部用户的全平台汇总, 非空时为该受益人的个人汇总</p>
     *
     * @param query 汇总入参 (钱包科目编码 + 受益账号ID)
     * @return 待入账金额合计, 无记录返回 0
     */
    Money sumPendingCommission(CciCommissionSumRpcQuery query);

    /**
     * 按受益账号分组汇总已入账 (ENTERED) 分佣金额
     *
     * <p>余额科目 sum balance_amount, CCI 科目 sum cci_amount, 均按受益账号分组;
     * 仅开放余额与 CCI 两科目, 其余拒绝;
     * 无已入账记录的账号不在结果中, 调用方按缺省 0 处理</p>
     *
     * @param query 分组汇总入参 (钱包科目编码 + 受益账号ID集)
     * @return 分组汇总行 (accountId + 合计金额), 无已入账记录返回空集
     */
    List<CciCommissionEnteredRpcVO> listEnteredCommission(CciCommissionEnteredRpcQuery query);
}
