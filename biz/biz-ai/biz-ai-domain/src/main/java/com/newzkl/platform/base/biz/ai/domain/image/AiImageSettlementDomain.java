package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 生图任务结算领域服务
 *
 * <p>把「落库 + 动账」圈成独立事务边界: 预扣、标记生成中、置失败并返还各为一个事务。
 * 供应商调用必须留在本类方法之外 —— 否则事务回滚会把供应商已受理的任务一起吞掉, 平台白付模型成本</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiImageSettlementDomain {

    /**
     * 扣减动账备注
     */
    private static final String REMARK_DEDUCT = "AI生图扣减";

    /**
     * 返还动账备注
     */
    private static final String REMARK_REFUND = "AI生图失败返还";

    private final AiTaskRepository taskRepository;
    private final AiWalletApi walletApi;

    /**
     * 建单并预扣
     *
     * <p>同一事务: 落任务与扣款任一失败一起回滚, 不留"扣了钱没任务"或"有任务没扣钱"的半笔状态</p>
     *
     * @param task    任务快照
     * @param revenue 预扣金额
     */
    @Transactional(rollbackFor = Exception.class)
    public void reserve(AiTaskDTO task, Money revenue) {
        taskRepository.save(task);
        walletApi.deduct(task.getAccountId(), revenue, task.getTaskNo(), REMARK_DEDUCT);
    }

    /**
     * 标记已提交供应商
     *
     * @param taskNo          本平台任务号
     * @param providerTaskId  供应商任务号
     * @param providerTraceId 供应商调用追踪号
     * @param attemptCount    提交尝试次数
     * @return 是否写入成功, false 表示任务不在待生成态(异常)
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean markGenerating(String taskNo, Long providerTaskId, String providerTraceId, Integer attemptCount) {
        return taskRepository.updateProviderSubmitted(taskNo, providerTaskId, providerTraceId, attemptCount) > 0;
    }

    /**
     * 置失败并返还营销金
     *
     * <p>同一事务, 且只在本轮条件更新命中(即本次才进入终态)时返还; 返还失败则整体回滚,
     * 任务退回非终态由轮询下一轮重试 —— 既不重复返还, 也不让用户白扣</p>
     *
     * @param task       任务快照
     * @param detailJson 供应商原始结果
     * @param errorMsg   失败原因
     * @return 是否由本次流转进入终态, false 表示已被并发抢先
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean failAndRefund(AiTaskDTO task, String detailJson, String errorMsg) {
        if (taskRepository.updateFailed(task.getTaskNo(), detailJson, errorMsg) <= 0) {
            return false;
        }
        walletApi.refund(task.getAccountId(), task.getCost(), task.getTaskNo(), REMARK_REFUND);
        return true;
    }

    /**
     * 置失败但不返还
     *
     * <p>用于「供应商已成功出图、仅我方转存未成」的收尾: 不属生图失败, 模型成本已实际发生,
     * 故只做终态流转, 不动营销金; 命中判定与返还分支同口径, 保证只流转一次</p>
     *
     * @param task       任务快照
     * @param detailJson 供应商原始结果
     * @param errorMsg   失败原因
     * @return 是否由本次流转进入终态, false 表示已被并发抢先
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean failWithoutRefund(AiTaskDTO task, String detailJson, String errorMsg) {
        return taskRepository.updateFailed(task.getTaskNo(), detailJson, errorMsg) > 0;
    }
}
