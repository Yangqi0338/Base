package com.newzkl.platform.base.biz.ai.domain.video;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiVideoQuotaRepository;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.task.*;
import com.newzkl.platform.base.biz.ai.model.video.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * 视频任务结算与额度流转
 */
@Service
@RequiredArgsConstructor
public class AiVideoSettlementDomain {

    /**
     * 活动生成态: 槽位只覆盖这些状态, 离开即释放
     */
    private static final Set<AiEnum.TaskStatus> ACTIVE_GENERATION_STATUSES = Set.of(
            AiEnum.TaskStatus.PENDING, AiEnum.TaskStatus.SUBMITTING, AiEnum.TaskStatus.GENERATING);

    private final AiTaskRepository tasks;
    private final AiVideoQuotaRepository quota;
    private final AiWalletApi wallet;

    /**
     * 创建并预扣视频任务
     * @param task 待创建任务
     * @param config 运行参数
     * @return 已创建任务或额度满时为空
     */
    @Transactional(rollbackFor = Exception.class)
    public AiTaskDTO reserve(AiTaskDTO task, AiVideoRuntimeConfigDTO config) {
        AiTaskDTO existing = tasks.getByIdempotentKey(AiEnum.TaskBizType.VIDEO, task.getAccountId(), task.getIdempotentKey());
        if (existing != null) { return existing; }
        if (!quota.hold(task.getTaskNo())) { return null; }
        tasks.save(task);
        wallet.deduct(task.getAccountId(), task.getCost(), task.getTaskNo(), sceneRemark(task));
        return task;
    }

    /**
     * 条件保存视频状态
     *
     * @param task 新任务数据
     * @param expected 原状态
     * @return 是否由本次更新
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean update(AiTaskDTO task, AiEnum.TaskStatus expected) {
        AiVideoTaskUpdateCommand command = new AiVideoTaskUpdateCommand();
        command.setTask(task);
        command.setExpectedStatus(expected);
        command.setExpectedVersion(task.getVideoVersion());
        if (tasks.updateVideo(command) == 0) { return false; }
        task.setVideoVersion((task.getVideoVersion() == null ? 0L : task.getVideoVersion()) + 1);
        if (!ACTIVE_GENERATION_STATUSES.contains(task.getStatus())) {
            // 槽位随状态离开活动生成态一起释放, 与状态变更同事务
            quota.release(task.getTaskNo());
        }
        return true;
    }

    /**
     * 保存生成产物并释放生成额度
     * @param task 已生成任务数据
     * @return 是否由本次更新
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean recordGenerated(AiTaskDTO task) {
        task.setStatus(AiEnum.TaskStatus.STORING);
        task.setNextActionAt(LocalDateTime.now());
        return update(task, AiEnum.TaskStatus.GENERATING);
    }

    /**
     * 对明确失败退款
     * @param task 明确拒绝或生成失败任务
     * @return 是否首次退款
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean failAndRefund(AiTaskDTO task) {
        AiEnum.TaskStatus expected = task.getStatus();
        if (expected != AiEnum.TaskStatus.SUBMITTING && expected != AiEnum.TaskStatus.GENERATING) {
            throw new IllegalStateException("只有明确失败的视频任务可以自动退款");
        }
        task.setStatus(AiEnum.TaskStatus.FAILED);
        task.setFinishTime(LocalDateTime.now());
        if (!update(task, expected)) { return false; }
        wallet.refund(task.getAccountId(), task.getCost(), task.getTaskNo(), sceneRemark(task));
        return true;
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
