package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;

/**
 * AI 做图钱包端口
 *
 * <p>AI 侧只表达「查余额 / 扣减 / 返还」语义, 具体科目与动账类型由实现收敛;
 * 实现走财务域 facade, 跨域调用不得上浮到应用层</p>
 */
public interface AiWalletApi {

    /**
     * 查询营销金余额
     *
     * @param accountId 账号 ID
     * @return 余额, 科目不存在返回 0 元
     */
    Money marketingBalance(Long accountId);

    /**
     * 扣减营销金
     *
     * <p>余额不足由财务域条件更新拦截</p>
     *
     * @param accountId 账号 ID
     * @param amount    扣减金额
     * @param bizNo     业务单号(记入动账关联键)
     * @param remark    备注
     */
    void deduct(Long accountId, Money amount, String bizNo, String remark);

    /**
     * 返还营销金
     *
     * @param accountId 账号 ID
     * @param amount    退还金额(取调用方冻结快照)
     * @param bizNo     业务单号(记入动账关联键)
     * @param remark    备注
     */
    void refund(Long accountId, Money amount, String bizNo, String remark);
}
