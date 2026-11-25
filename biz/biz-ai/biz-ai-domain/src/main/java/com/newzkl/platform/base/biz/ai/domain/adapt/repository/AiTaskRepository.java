package com.newzkl.platform.base.biz.ai.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTaskScanQuery;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTaskUpdateCommand;

import java.util.Collection;
import java.util.List;

/**
 * AI 生成任务持久化端口
 */
public interface AiTaskRepository {

    /**
     * 条件更新视频任务
     * @param command 更新条件和数据
     * @return 实际更新行数
     */
    int updateVideo(AiVideoTaskUpdateCommand command);

    /**
     * 查询到期的视频任务
     * @param query 状态和到期条件
     * @return 待推进任务
     */
    List<AiTaskDTO> scanVideo(AiVideoTaskScanQuery query);

    /**
     * 是否存在等待重试的视频任务
     * @return 已进入提交或排队流程的待提交任务存在时返回 true
     */
    boolean existsQueuedVideo();

    /**
     * 保存任务
     *
     * @param task 待保存任务
     * @return 任务主键
     */
    Long save(AiTaskDTO task);

    /**
     * 按任务号查任务
     *
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @return 任务, 不存在返回 null
     */
    AiTaskDTO getByTaskNo(Long accountId, String taskNo);

    /**
     * 按批次号查账号下的任务
     *
     * @param accountId 账号 ID
     * @param batchNo   批次号
     * @param bizType   业务类型
     * @return 批次内任务, 按任务主键升序; 批次不存在返回空列表
     */
    List<AiTaskDTO> listByBatchNo(Long accountId, String batchNo, AiEnum.TaskBizType bizType);

    /**
     * 按幂等键查任务
     *
     * @param bizType       业务类型
     * @param accountId     账号 ID
     * @param idempotentKey 幂等键
     * @return 任务, 不存在返回 null
     */
    AiTaskDTO getByIdempotentKey(AiEnum.TaskBizType bizType, Long accountId, String idempotentKey);

    /**
     * 标记已提交供应商
     *
     * @param taskNo          本平台任务号
     * @param providerTaskId  供应商任务号
     * @param providerTraceId 供应商调用追踪号
     * @param attemptCount    提交尝试次数
     * @return 影响行数
     */
    int updateProviderSubmitted(String taskNo, Long providerTaskId, String providerTraceId, Integer attemptCount);

    /**
     * 落供应商原始产出并置转存中
     *
     * @param taskNo       本平台任务号
     * @param providerUrls 供应商原始产出地址
     * @param detailJson   供应商原始结果 JSON
     * @return 影响行数, 0 表示已被并发流转抢先
     */
    int updateGenerated(String taskNo, List<String> providerUrls, String detailJson);

    /**
     * 落我方存储产出并置成功
     *
     * @param taskNo  本平台任务号
     * @param ossUrls 我方存储产出地址
     * @return 影响行数, 0 表示任务已不是转存中
     */
    int updateStored(String taskNo, List<String> ossUrls);

    /**
     * 置失败终态
     *
     * @param taskNo     本平台任务号
     * @param detailJson 供应商原始结果 JSON
     * @param errorMsg   失败原因
     * @return 影响行数, 0 表示已被并发流转抢先
     */
    int updateFailed(String taskNo, String detailJson, String errorMsg);

    /**
     * 捡取指定状态的未完成任务
     *
     * @param bizType  业务类型
     * @param statuses 需要捡取的状态集合
     * @param limit    单次最多处理条数
     * @return 未完成任务列表
     */
    List<AiTaskDTO> listUnfinished(AiEnum.TaskBizType bizType, Collection<AiEnum.TaskStatus> statuses, int limit);

    /**
     * 分页查询账号下的任务
     *
     * @param bizType   业务类型, 空表示不限类型
     * @param accountId 账号 ID
     * @param query     查询条件
     * @return 任务分页
     */
    Page<AiTaskDTO> page(AiEnum.TaskBizType bizType, Long accountId, AiTaskQuery query);
}
