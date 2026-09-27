package com.newzkl.platform.base.biz.ai.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskBizType;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskStatus;

import java.util.List;

/**
 * AI 生成任务持久化端口
 *
 * <p>生图/生视频共用一张任务表, 按业务类型隔离; 终态流转一律走条件更新以保证互斥</p>
 */
public interface AiTaskRepository {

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
     * 按幂等键查任务
     *
     * @param bizType       业务类型
     * @param accountId     账号 ID
     * @param idempotentKey 幂等键
     * @return 任务, 不存在返回 null
     */
    AiTaskDTO getByIdempotentKey(AiTaskBizType bizType, Long accountId, String idempotentKey);

    /**
     * 标记已提交供应商
     *
     * <p>仅当任务仍为待生成时可写入, 供应商任务号与尝试次数一旦落库不再变更</p>
     *
     * @param taskNo         本平台任务号
     * @param providerTaskId 供应商任务号
     * @param attemptCount   提交尝试次数
     * @return 影响行数
     */
    int updateProviderSubmitted(String taskNo, Long providerTaskId, Integer attemptCount);

    /**
     * 落任务终态
     *
     * <p>仅当任务处于非终态时可写入, 保证核销/返还互斥且只发生一次</p>
     *
     * @param taskNo     本平台任务号
     * @param status     终态
     * @param resultUrls 产出地址列表
     * @param detailJson 供应商原始结果 JSON
     * @param errorMsg   失败原因
     * @return 影响行数, 0 表示已被其它并发流转抢先
     */
    int updateFinished(String taskNo, AiTaskStatus status, List<String> resultUrls,
                       String detailJson, String errorMsg);

    /**
     * 捡取未完成任务
     *
     * <p>未完成 = 待生成或生成中; 供服务端轮询逐步推进到终态, 按主键升序取前 limit 条</p>
     *
     * @param bizType 业务类型
     * @param limit   单次最多处理条数
     * @return 未完成任务列表
     */
    List<AiTaskDTO> listUnfinished(AiTaskBizType bizType, int limit);

    /**
     * 分页查询账号下某类型的任务
     *
     * @param bizType   业务类型
     * @param accountId 账号 ID
     * @param query     查询条件
     * @return 任务分页
     */
    Page<AiTaskDTO> page(AiTaskBizType bizType, Long accountId, AiTaskQuery query);
}
