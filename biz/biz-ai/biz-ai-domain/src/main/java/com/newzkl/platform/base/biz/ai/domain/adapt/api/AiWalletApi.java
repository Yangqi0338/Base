package com.newzkl.platform.base.biz.ai.domain.adapt.api;

/**
 * AI 算力钱包端口
 *
 * <p>AI 侧只表达「查算力余额 / 扣减算力 / 返还算力」语义, 具体科目与动账类型由实现收敛;
 * 实现走财务域 facade, 跨域调用不得上浮到应用层</p>
 */
public interface AiWalletApi {

    /**
     * 查询算力余额
     *
     * @param accountId 账号 ID
     * @return 算力余额, 科目不存在返回 0
     */
    Long computingBalance(Long accountId);

    /**
     * 扣减算力
     *
     * <p>算力不足由财务域条件更新拦截, 实现翻译为算力余额不足错误</p>
     *
     * @param accountId 账号 ID
     * @param computing 扣减算力
     * @param bizNo     业务单号(记入动账关联键)
     * @param remark    备注
     */
    void deduct(Long accountId, Long computing, String bizNo, String remark);

    /**
     * 返还算力
     *
     * @param accountId 账号 ID
     * @param computing 退还算力(取调用方冻结快照)
     * @param bizNo     业务单号(记入动账关联键)
     * @param remark    备注
     */
    void refund(Long accountId, Long computing, String bizNo, String remark);
}
