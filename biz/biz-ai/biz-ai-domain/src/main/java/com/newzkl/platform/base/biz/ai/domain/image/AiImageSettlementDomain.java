package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 生图任务结算领域服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiImageSettlementDomain {

    private final AiTaskRepository taskRepository;
    private final AiWalletApi walletApi;

    /**
     * 建单并预扣算力
     *
     * @param task    任务快照
     * @param revenue 预扣算力
     */
    @Transactional(rollbackFor = Exception.class)
    public void reserve(AiTaskDTO task, Long revenue) {
        taskRepository.save(task);
        walletApi.deduct(task.getAccountId(), revenue, task.getTaskNo(), sceneRemark(task));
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
     * 置失败并返还算力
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
        walletApi.refund(task.getAccountId(), task.getCost(), task.getTaskNo(), sceneRemark(task));
        return true;
    }

    /**
     * 置失败但不返还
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

    /**
     * 动账备注取任务场景展示名
     *
     * @param task 任务快照
     * @return 场景展示名
     */
    private static String sceneRemark(AiTaskDTO task) {
        return AiEnum.ModelSceneCode.valueOf(task.getScene()).getValue();
    }
}
