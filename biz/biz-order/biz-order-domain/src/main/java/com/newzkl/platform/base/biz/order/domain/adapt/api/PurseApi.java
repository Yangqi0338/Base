package com.newzkl.platform.base.biz.order.domain.adapt.api;

import com.newzkl.platform.base.biz.order.model.dto.MemberComboBalanceDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.HuiFuPurseInfo;

/**
 * 账户钱包出站端口
 *
 * @author KC
 */
public interface PurseApi {

    /**
     * 查询渠道商汇付钱包信息
     *
     * @param channelId 渠道商ID
     * @return 汇付钱包信息
     */
    HuiFuPurseInfo queryHuiFuPurse(Long channelId);

    /**
     * 查会员余额与 CCI 账户余额快照
     *
     * <p>组合支付抵扣计算的数据源: 余额/CCI 两科目当前余额,
     * 账户无该科目行或余额为空按 0 处理</p>
     *
     * @param accountId 会员账号ID
     * @return 余额与 CCI 快照, 两科目恒非 null
     */
    MemberComboBalanceDTO queryComboBalance(Long accountId);

    /**
     * 组合支付直接扣款
     *
     * <p>拉起支付前把 CCI/余额支付部分从会员钱包真实扣减出账;
     * 任一科目扣款失败(余额不足)即整单支付失败, 已扣部分当场返还后重抛</p>
     *
     * @param orderNo       交易单号 (扣款流水业务单号)
     * @param accountId     会员账号ID
     * @param cciAmount     CCI 扣款金额 (0 跳过)
     * @param balanceAmount 余额扣款金额 (0 跳过)
     */
    void deductComboPay(String orderNo, Long accountId, Money cciAmount, Money balanceAmount);

    /**
     * 按业务单号返还组合支付扣款
     *
     * <p>汇付支付失败(订单取消/支付超时关单/拉起支付失败)后把已扣金额返还入账;
     * 无扣款流水时静默返回, 已返还科目幂等跳过</p>
     *
     * @param orderNo 交易单号 (扣款流水业务单号)
     */
    void refundComboPay(String orderNo);
}
