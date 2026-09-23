package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.compute.AiComputeDeductCmd;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeGiftCmd;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeRefundCmd;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeWallet;

/**
 * 算力钱包出站端口（biz-ai 对财务域算力动账的统一依赖）
 *
 * <p>按聚合收敛: 供应商算力的余额查询与预扣/返还/赠送共用同一端口,
 * 入出参均为本域整数算力模型, 财务域金额换算不泄漏到 AI 域</p>
 *
 * @author Reach
 */
public interface AiComputeWalletApi {

    /**
     * 查询供应商算力钱包
     *
     * <p>未开户或无算力科目时余额按 0 返回, 不触发建科目</p>
     *
     * @param accountId 供应商账号ID
     * @return 算力钱包快照(余额与累计额度, 整数算力)
     */
    AiComputeWallet queryWallet(Long accountId);

    /**
     * 算力预扣
     *
     * <p>余额不足抛业务异常且不落账; 同幂等键重复预扣被拒绝</p>
     *
     * @param cmd 预扣命令(账号 / 幂等键 / 算力值 / 备注)
     */
    void deduct(AiComputeDeductCmd cmd);

    /**
     * 算力返还
     *
     * <p>同幂等键重复返还仅入账一次</p>
     *
     * @param cmd 返还命令(账号 / 幂等键 / 算力值 / 备注)
     */
    void refund(AiComputeRefundCmd cmd);

    /**
     * 平台赠送算力
     *
     * <p>同幂等键重复赠送被拒绝; 上限与审批由编排层把关</p>
     *
     * @param cmd 赠送命令(账号 / 幂等键 / 算力值 / 备注)
     */
    void gift(AiComputeGiftCmd cmd);
}
