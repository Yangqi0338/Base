package com.newzkl.platform.base.biz.ai.domain.creation;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.MaterialImportApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.task.AiBatchRes;
import com.newzkl.platform.base.biz.ai.model.task.AiCreationRecordRes;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoResultDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * AI 创作记录领域服务
 *
 * <p>把生图与生视频任务装配为同一展示模型: 模型名批量回填、提示词按业务类型解析、视频结果扁平化集中此处;
 * 素材库导入状态经本域端口批量回填;
 * 只读任务表, 不触发供应商调用, 不改动任务的资金与状态链路</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiCreationDomain {

    /**
     * 视频任务场景展示名
     */
    private static final String VIDEO_SCENE_NAME = AiEnum.ModelSceneCode.VIDEO_GENERATE.getValue();

    /**
     * 请求快照中的用户意图字段
     * @ext 生图场景图与详情页套图使用
     */
    private static final String FIELD_USER_PROMPT = "userPrompt";

    /**
     * 请求快照中的补充生成要求字段
     * @ext 生图主图套图使用
     */
    private static final String FIELD_USER_INPUT = "userInput";

    /**
     * 请求快照中的白底图背景结构
     */
    private static final String FIELD_BACKGROUND = "background";

    /**
     * 请求快照中的提示词字段
     * @ext 白底图取 background.prompt, 生视频取 prompt
     */
    private static final String FIELD_PROMPT = "prompt";

    /**
     * 请求快照中的关联商品字段
     */
    private static final String FIELD_SPU_ID = "spuId";

    private final AiTaskRepository taskRepository;
    private final AiModelConfigApi modelConfigApi;
    private final MaterialImportApi materialImportApi;

    /**
     * 分页查询创作记录
     *
     * <p>业务类型为空即混排生图与生视频, 按创建顺序倒序</p>
     *
     * @param accountId 账号 ID
     * @param query     查询条件
     * @return 创作记录分页
     */
    public Page<AiCreationRecordRes> page(Long accountId, AiTaskQuery query) {
        Page<AiTaskDTO> dtoPage = taskRepository.page(query.getBizType(), accountId, query);
        Page<AiCreationRecordRes> resPage = new Page<>(dtoPage.getCurrent(), dtoPage.getSize(), dtoPage.getTotal());
        resPage.setRecords(assemble(accountId, dtoPage.getRecords()));
        return resPage;
    }

    /**
     * 按任务号查询单条创作记录
     *
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @return 创作记录
     * @throws BusinessException 任务不存在或不属于当前账号时抛出
     */
    public AiCreationRecordRes result(Long accountId, String taskNo) {
        AiTaskDTO task = taskRepository.getByTaskNo(accountId, taskNo);
        ThrowsException.isTrue(task == null, BaseErrorCode.NODATA.getCode(), "创作任务不存在");
        return toRes(task, modelNameOf(task), uploadedTaskNos(accountId, List.of(task)));
    }

    /**
     * 按批次号查询批次任务
     *
     * <p>批次号由服务端按批次统一生成且全局唯一, 查询不区分业务类型;
     * 只返回当前账号下的任务, 避免越权访问</p>
     *
     * @param accountId 账号 ID
     * @param batchNo   批次号
     * @return 批次整体状态与逐任务记录
     */
    public AiBatchRes batchResult(Long accountId, String batchNo) {
        List<AiTaskDTO> tasks = taskRepository.listByBatchNo(accountId, batchNo, null);
        ThrowsException.isTrue(tasks.isEmpty(), BaseErrorCode.NODATA.getCode(), "批次不存在");
        int successCount = 0;
        int failedCount = 0;
        int processingCount = 0;
        long totalCost = 0L;
        for (AiTaskDTO task : tasks) {
            if (task.getStatus() == AiEnum.TaskStatus.SUCCESS) {
                successCount++;
            } else if (task.getStatus() == AiEnum.TaskStatus.FAILED) {
                failedCount++;
            } else {
                processingCount++;
            }
            totalCost += task.getCost() == null ? 0L : task.getCost();
        }
        AiEnum.BatchStatus status = batchStatus(tasks.size(), successCount, processingCount);
        AiBatchRes res = new AiBatchRes();
        res.setBatchNo(batchNo);
        res.setStatus(status);
        res.setStatusName(status.getValue());
        res.setTotalCount(tasks.size());
        res.setSuccessCount(successCount);
        res.setFailedCount(failedCount);
        res.setProcessingCount(processingCount);
        res.setTotalCost(totalCost);
        res.setTasks(assemble(accountId, tasks));
        return res;
    }

    /**
     * 按子任务状态聚合批次整体状态
     *
     * @param total           任务总数
     * @param successCount    成功任务数
     * @param processingCount 处理中任务数
     * @return 批次整体状态
     */
    private static AiEnum.BatchStatus batchStatus(int total, int successCount, int processingCount) {
        if (processingCount > 0) {
            return AiEnum.BatchStatus.PROCESSING;
        }
        if (successCount == total) {
            return AiEnum.BatchStatus.SUCCESS;
        }
        if (successCount == 0) {
            return AiEnum.BatchStatus.FAILED;
        }
        return AiEnum.BatchStatus.PARTIAL_SUCCESS;
    }

    /**
     * 批量装配创作记录, 模型名与素材库导入状态一次回填
     *
     * @param accountId 账号 ID
     * @param tasks     任务列表
     * @return 创作记录列表
     */
    private List<AiCreationRecordRes> assemble(Long accountId, List<AiTaskDTO> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        List<Long> modelIds = CollUtil.map(tasks, AiTaskDTO::getModelId, true);
        Map<Long, String> modelNames = modelConfigApi.modelNames(modelIds);
        Set<String> uploadedNos = uploadedTaskNos(accountId, tasks);
        return tasks.stream().map(task -> toRes(task, modelNames.get(task.getModelId()), uploadedNos)).toList();
    }

    /**
     * 批量取已转入素材库的任务号
     *
     * @param accountId 账号 ID
     * @param tasks     任务列表
     * @return 已转入素材库的任务号集合, 无任务号时为空集
     */
    private Set<String> uploadedTaskNos(Long accountId, List<AiTaskDTO> tasks) {
        List<String> taskNos = tasks.stream().map(AiTaskDTO::getTaskNo).filter(StrUtil::isNotBlank).distinct().toList();
        if (taskNos.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(materialImportApi.importedTaskNos(accountId, taskNos));
    }

    /**
     * 取单条任务的模型名
     *
     * @param task 任务
     * @return 模型名, 未命中返回空串
     */
    private String modelNameOf(AiTaskDTO task) {
        if (task.getModelId() == null) {
            return "";
        }
        return modelConfigApi.modelNames(List.of(task.getModelId())).getOrDefault(task.getModelId(), "");
    }

    /**
     * 任务实体 → 创作记录出参
     *
     * @param task              任务
     * @param modelName         模型名
     * @param uploadedTaskNos   已转入素材库的任务号集合
     * @return 创作记录
     */
    private static AiCreationRecordRes toRes(AiTaskDTO task, String modelName, Set<String> uploadedTaskNos) {
        AiCreationRecordRes res = new AiCreationRecordRes();
        res.setTaskNo(task.getTaskNo());
        res.setBizType(task.getBizType());
        res.setScene(task.getScene());
        res.setSceneName(sceneNameOf(task));
        res.setCategory(task.getCategory());
        JSONObject params = requestParamsOf(task);
        res.setSpuId(spuIdOf(params));
        res.setModelName(modelName == null ? "" : modelName);
        res.setPrompt(promptOf(task, params));
        res.setStatus(task.getStatus());
        res.setStatusName(task.getStatus() == null ? null : task.getStatus().getValue());
        boolean video = task.getBizType() == AiEnum.TaskBizType.VIDEO;
        // 对外只暴露我方存储地址: 转存完成前为空, 供应商临时地址不外泄
        res.setImageUrls(video ? List.of() : nullToEmpty(task.getOssUrls()));
        if (video) {
            fillVideo(task, res);
        }
        res.setErrorMsg(task.getStatus() == AiEnum.TaskStatus.FAILED ? failMessageOf(task) : null);
        res.setCost(task.getCost());
        res.setMaterialUploaded(uploadedTaskNos.contains(task.getTaskNo()));
        res.setCreateTime(task.getCreateTime());
        res.setCategory(task.getCategory());
        return res;
    }

    /**
     * 失败提示（图片设计按实际返还口径返回，其余场景沿用统一文案）
     *
     * @param task 任务
     * @return 失败提示
     */
    private static String failMessageOf(AiTaskDTO task) {
        if (AiEnum.ModelSceneCode.IMAGE_DESIGN.name().equals(task.getScene())
                && StrUtil.isNotBlank(task.getErrorMsg())) {
            return task.getErrorMsg();
        }
        return "当前服务繁忙，本次操作未产生费用，请稍后重试";
    }

    /**
     * 填充视频产出, 仅成功任务解析结果快照
     *
     * @param task 任务
     * @param res  创作记录
     */
    private static void fillVideo(AiTaskDTO task, AiCreationRecordRes res) {
        if (task.getStatus() != AiEnum.TaskStatus.SUCCESS || StrUtil.isBlank(task.getResultDetail())) {
            return;
        }
        try {
            List<AiVideoResultDTO> results = JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class);
            if (results.isEmpty()) {
                return;
            }
            AiVideoResultDTO first = results.get(0);
            res.setVideoUrl(first.getVideoUrl());
            res.setWatermarkedVideoUrl(first.getWatermarkedVideoUrl());
        } catch (Exception e) {
            log.warn("视频创作记录结果解析失败 taskNo={}, {}", task.getTaskNo(), e.getMessage());
        }
    }

    /**
     * 解析任务请求参数快照
     *
     * @param task 任务
     * @return 请求参数, 快照缺失或解析失败为空
     */
    private static JSONObject requestParamsOf(AiTaskDTO task) {
        if (StrUtil.isBlank(task.getRequestParams())) {
            return null;
        }
        try {
            return JSONUtil.parseObj(task.getRequestParams());
        } catch (Exception e) {
            log.warn("创作记录请求参数解析失败 taskNo={}, {}", task.getTaskNo(), e.getMessage());
            return null;
        }
    }

    /**
     * 从请求快照取关联商品
     *
     * @param params 请求参数
     * @return 商品主键, 未关联商品为空
     */
    private static Long spuIdOf(JSONObject params) {
        return params == null ? null : params.getLong(FIELD_SPU_ID);
    }

    /**
     * 从请求快照解析提示词
     *
     * <p>场景图与详情页套图取用户意图, 主图套图取补充生成要求, 白底图取广告文案;
     * 生视频取干预提示词; 缺失降级为空串</p>
     *
     * @param task   任务
     * @param params 请求参数
     * @return 提示词
     */
    private static String promptOf(AiTaskDTO task, JSONObject params) {
        if (params == null) {
            return "";
        }
        if (task.getBizType() == AiEnum.TaskBizType.VIDEO) {
            return StrUtil.nullToEmpty(params.getStr(FIELD_PROMPT));
        }
        if (AiEnum.ModelSceneCode.WHITE_BG.name().equals(task.getScene())) {
            JSONObject background = params.getJSONObject(FIELD_BACKGROUND);
            return background == null ? "" : StrUtil.nullToEmpty(background.getStr(FIELD_PROMPT));
        }
        if (AiEnum.ModelSceneCode.MAIN_IMAGE_SET.name().equals(task.getScene())) {
            return StrUtil.nullToEmpty(params.getStr(FIELD_USER_INPUT));
        }
        return StrUtil.nullToEmpty(params.getStr(FIELD_USER_PROMPT));
    }

    /**
     * 取场景展示名
     *
     * @param task 任务
     * @return 场景展示名, 未知场景码返回原码
     */
    private static String sceneNameOf(AiTaskDTO task) {
        String scene = task.getScene();
        if (StrUtil.isBlank(scene)) {
            return "";
        }
        if (task.getBizType() == AiEnum.TaskBizType.VIDEO) {
            return VIDEO_SCENE_NAME;
        }
        for (AiEnum.ModelSceneCode it : AiEnum.ModelSceneCode.values()) {
            if (it.getModelType() == AiEnum.ModelType.IMAGE && it.name().equals(scene)) {
                return it.getValue();
            }
        }
        return scene;
    }

    /**
     * 空列表兜底
     *
     * @param urls 地址列表
     * @return 非空列表
     */
    private static List<String> nullToEmpty(List<String> urls) {
        return urls == null ? List.of() : urls;
    }
}
