package com.newzkl.platform.base.biz.ai.domain.image;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageProviderApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.domain.calllog.AiTaskCallLogContext;
import com.newzkl.platform.base.biz.ai.domain.calllog.AiTaskCallLogDomain;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawStatus;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImagePrice;
import com.newzkl.platform.base.biz.ai.model.image.AiImagePricing;
import com.newzkl.platform.base.biz.ai.model.image.AiImageScene;
import com.newzkl.platform.base.biz.ai.model.image.AiImageTaskRes;
import com.newzkl.platform.base.biz.ai.model.calllog.AiTaskCallLogStatus;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskBizType;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskStatus;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 做图领域服务
 *
 * <p>编排生图主流程: 余额判断 → 预扣 → 提交供应商 → 落任务态 → 轮询结果/失败返还;
 * 每次模型调用尝试同步落一条调用日志供运营查询。任务落 {@code ai_task}(bizType=IMAGE),
 * 与生视频共用一套状态机。先审后调的内容审核与平台 OSS 存储(含水印)见方法内 TODO</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiImageDomain {

    /**
     * 提交供应商的最大尝试次数(1 次重试)
     */
    private static final int SUBMIT_MAX_ATTEMPTS = 2;

    /**
     * 生图业务类型
     */
    private static final AiTaskBizType BIZ_TYPE = AiTaskBizType.IMAGE;

    /**
     * 扣减动账备注
     */
    private static final String REMARK_DEDUCT = "AI生图扣减";

    /**
     * 返还动账备注
     */
    private static final String REMARK_REFUND = "AI生图失败返还";

    /**
     * 提交失败提示
     */
    private static final String MESSAGE_SUBMIT_FAILED = "模型调用失败，营销金已退回";

    /**
     * 生图模型/接口名(日志展示)
     * @ext TODO 生视频接入后按业务类型分别取模型名
     */
    private static final String MODEL_IMAGE_API = "绘图图片API";

    /**
     * 输入摘要长度上限
     */
    private static final int SUMMARY_MAX_LENGTH = 200;

    private final AiTaskRepository taskRepository;
    private final AiImagePromptResolver promptResolver;
    private final AiImageSceneStrategyFactory strategyFactory;
    private final AiWalletApi walletApi;
    private final AiImageProviderApi providerApi;
    private final AiTaskCallLogDomain callLogDomain;

    /**
     * 查询营销金余额
     *
     * @param accountId 账号 ID
     * @return 余额
     */
    public Money marketingBalance(Long accountId) {
        return walletApi.marketingBalance(accountId);
    }

    /**
     * 发起生图任务
     *
     * <p>先判余额(不足直接引导充值, 不落任务不扣费) → 落任务 → 预扣营销金 → 提交供应商(失败重试 1 次,
     * 仍失败返还并置失败)。同账号同幂等键复用已有任务, 不重复扣费</p>
     *
     * @param accountId 账号 ID
     * @param req       发起请求
     * @param pricing   各档单张定价(营收 + 模型成本)
     * @return 发起结果
     */
    @Transactional(rollbackFor = Exception.class)
    public AiImageGenerateRes create(Long accountId, AiImageDrawRequest req, AiImagePricing pricing) {
        AiTaskDTO exist = taskRepository.getByIdempotentKey(BIZ_TYPE, accountId, req.idempotentKey());
        if (exist != null) {
            return new AiImageGenerateRes(exist.getTaskNo(), exist.getStatus(), statusName(exist.getStatus()),
                    exist.getCost(), walletApi.marketingBalance(accountId), "请勿重复提交");
        }

        AiImageSceneStrategy strategy = strategyFactory.get(req.scene());
        String itemDescription = promptResolver.resolve(req.scene(), req.itemDescription());
        AiImageDrawCommand command = strategy.build(req, itemDescription);
        AiImagePrice quote = AiImagePricingRule.quote(command, pricing);
        if (!quote.positive()) {
            throw new BusinessException(BaseErrorCode.PARAM, "生图单价未配置或出图张数为0");
        }

        // TODO 商品图有效性校验(格式 jpg/png/webp、大小与分辨率下限): 上传走平台通用通道, 此处暂只校验非空
        if (walletApi.marketingBalance(accountId).smallerThan(quote.revenue())) {
            throw new BusinessException(BaseErrorCode.PARAM, "营销金余额不足，请先充值");
        }

        // TODO 生成前内容审核: 提示词模板 + 上传商品图一起过审, 先审后调, 不过审不扣费不调模型
        String taskNo = String.valueOf(SnowflakeGenerator.getSnowflakeId());
        taskRepository.save(buildTask(accountId, taskNo, req, command, quote));
        walletApi.deduct(accountId, quote.revenue(), taskNo, REMARK_DEDUCT);

        SubmitOutcome outcome = submitWithRetry(command, accountId, taskNo, quote);
        if (outcome.providerTaskId() == null) {
            taskRepository.updateFinished(taskNo, AiTaskStatus.FAILED, null, null, MESSAGE_SUBMIT_FAILED);
            walletApi.refund(accountId, quote.revenue(), taskNo, REMARK_REFUND);
            return new AiImageGenerateRes(taskNo, AiTaskStatus.FAILED,
                    statusName(AiTaskStatus.FAILED), quote.revenue(), walletApi.marketingBalance(accountId),
                    MESSAGE_SUBMIT_FAILED);
        }

        taskRepository.updateProviderSubmitted(taskNo, outcome.providerTaskId(), outcome.attempts());
        return new AiImageGenerateRes(taskNo, AiTaskStatus.GENERATING,
                statusName(AiTaskStatus.GENERATING), quote.revenue(),
                walletApi.marketingBalance(accountId), null);
    }

    /**
     * 查询任务结果
     *
     * <p>终态任务直接返回; 生成中则回源供应商: 成功落图, 失败/审核不通过置失败并返还营销金(仅一次);
     * 终态流转成功时才补一条终态调用日志, 与失败尝试日志共同构成完整调用流水</p>
     *
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @return 任务结果
     */
    public AiImageTaskRes queryResult(Long accountId, String taskNo) {
        AiTaskDTO task = requireTask(accountId, taskNo);
        if (task.getStatus().isTerminal() || task.getProviderTaskId() == null) {
            return toRes(task);
        }

        AiImageDrawResult result;
        try {
            result = providerApi.query(task.getProviderTaskId());
        } catch (Exception e) {
            log.warn("生图结果回源失败 taskNo={}, {}", taskNo, e.getMessage());
            return toRes(task);
        }

        if (result.status() == AiImageDrawStatus.SUCCESS) {
            // TODO 存储平台 OSS 并加隐形水印 + 产出内容复审(过审才可上架): 当前直接回用供应商图片地址
            if (taskRepository.updateFinished(taskNo, AiTaskStatus.SUCCESS, result.imageUrls(),
                    result.detailJson(), null) > 0) {
                recordFinal(task, AiTaskCallLogStatus.SUCCESS, null);
            }
        } else if (result.status() != AiImageDrawStatus.GENERATING) {
            if (taskRepository.updateFinished(taskNo, AiTaskStatus.FAILED, null,
                    result.detailJson(), failMessage(result)) > 0) {
                walletApi.refund(accountId, task.getCost(), taskNo, REMARK_REFUND);
                recordFinal(task, logStatus(result.status()), failMessage(result));
            }
        }
        return toRes(requireTask(accountId, taskNo));
    }

    /**
     * 分页查询生图任务
     *
     * @param accountId 账号 ID
     * @param query     查询条件
     * @return 任务分页
     */
    public Page<AiImageTaskRes> page(Long accountId, AiTaskQuery query) {
        Page<AiTaskDTO> dtoPage = taskRepository.page(BIZ_TYPE, accountId, query);
        Page<AiImageTaskRes> resPage = new Page<>(dtoPage.getCurrent(), dtoPage.getSize(), dtoPage.getTotal());
        resPage.setRecords(dtoPage.getRecords().stream().map(AiImageDomain::toRes).toList());
        return resPage;
    }

    /**
     * 按任务号查任务, 不存在即抛业务异常
     *
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @return 任务
     */
    private AiTaskDTO requireTask(Long accountId, String taskNo) {
        AiTaskDTO task = taskRepository.getByTaskNo(accountId, taskNo);
        if (task == null) {
            throw new BusinessException(BaseErrorCode.NODATA, "生图任务不存在");
        }
        return task;
    }

    /**
     * 提交供应商, 失败自动重试; 每次失败尝试落一条调用日志
     *
     * @param command   绘制指令
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @param quote     任务定价快照
     * @return 提交结果(供应商任务号 + 尝试次数)
     */
    private SubmitOutcome submitWithRetry(AiImageDrawCommand command, Long accountId, String taskNo,
                                         AiImagePrice quote) {
        AiTaskCallLogContext logContext = attemptContext(command, accountId, taskNo, quote);
        String lastError = "供应商未返回任务号";
        for (int attempt = 1; attempt <= SUBMIT_MAX_ATTEMPTS; attempt++) {
            long startMs = System.currentTimeMillis();
            try {
                Long providerTaskId = providerApi.submit(command);
                if (providerTaskId != null) {
                    return new SubmitOutcome(providerTaskId, attempt);
                }
                log.warn("生图提交未返回供应商任务号 taskNo={} attempt={}", taskNo, attempt);
            } catch (Exception e) {
                lastError = e.getMessage();
                log.warn("生图提交失败 taskNo={} attempt={}, {}", taskNo, attempt, e.getMessage());
            }
            callLogDomain.recordAttempt(logContext, attempt, System.currentTimeMillis() - startMs, lastError);
        }
        return new SubmitOutcome(null, SUBMIT_MAX_ATTEMPTS);
    }

    /**
     * 补一条终态调用日志(成功/失败/超时/审核拦截)
     *
     * @param task     任务(含定价与尝试次数快照)
     * @param status   日志状态
     * @param errorMsg 失败原因
     */
    private void recordFinal(AiTaskDTO task, AiTaskCallLogStatus status, String errorMsg) {
        callLogDomain.recordFinal(finalContext(task), status, attemptOf(task),
                elapsedMs(task.getCreateTime()), errorMsg);
    }

    /**
     * 提交阶段日志上下文(定价与张数按绘制指令快照)
     *
     * @param command   绘制指令
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @param quote     任务定价快照
     * @return 日志上下文
     */
    private static AiTaskCallLogContext attemptContext(AiImageDrawCommand command, Long accountId,
                                                      String taskNo, AiImagePrice quote) {
        return new AiTaskCallLogContext(BIZ_TYPE, accountId, taskNo,
                command.scene().name(), command.scene().getValue(), MODEL_IMAGE_API,
                quote.modelCost(), quote.revenue(), AiImagePricingRule.quantity(command), null, summaryOf(command));
    }

    /**
     * 终态日志上下文(取任务上已冻结的快照, 与扣费/返还同源)
     *
     * @param task 任务
     * @return 日志上下文
     */
    private static AiTaskCallLogContext finalContext(AiTaskDTO task) {
        return new AiTaskCallLogContext(BIZ_TYPE, task.getAccountId(), task.getTaskNo(),
                task.getScene(), sceneValue(task.getScene()), MODEL_IMAGE_API,
                task.getModelCost(), task.getCost(), task.getQuantity(),
                task.getProviderTaskId(), task.getRequestParams());
    }

    /**
     * 任务的提交尝试次数
     *
     * @param task 任务
     * @return 尝试次数, 未落库视为 1 次
     */
    private static int attemptOf(AiTaskDTO task) {
        return task.getAttemptCount() != null ? task.getAttemptCount() : 1;
    }

    /**
     * 组装任务实体(消耗、成本与请求参数按快照冻结)
     *
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @param req       发起请求
     * @param command   绘制指令
     * @param quote     定价快照
     * @return 任务实体
     */
    private AiTaskDTO buildTask(Long accountId, String taskNo, AiImageDrawRequest req,
                               AiImageDrawCommand command, AiImagePrice quote) {
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo(taskNo);
        task.setBizType(BIZ_TYPE);
        task.setAccountId(accountId);
        task.setScene(req.scene().name());
        task.setStatus(AiTaskStatus.PENDING);
        task.setCost(quote.revenue());
        task.setModelCost(quote.modelCost());
        task.setQuantity(AiImagePricingRule.quantity(command));
        task.setRequestParams(JSONUtil.toJsonStr(command));
        task.setIdempotentKey(req.idempotentKey());
        return task;
    }

    /**
     * 供应商状态 → 日志状态
     *
     * @param status 供应商任务状态
     * @return 日志状态
     */
    private static AiTaskCallLogStatus logStatus(AiImageDrawStatus status) {
        return switch (status) {
            case REVIEW_REJECTED -> AiTaskCallLogStatus.REVIEW_BLOCKED;
            case SUCCESS -> AiTaskCallLogStatus.SUCCESS;
            case GENERATING -> null;
            default -> AiTaskCallLogStatus.FAILED;
        };
    }

    /**
     * 输入摘要(场景 + 提示词截断)
     *
     * @param command 绘制指令
     * @return 摘要文本
     */
    private static String summaryOf(AiImageDrawCommand command) {
        return StrUtil.format("{}|{}", command.scene().getValue(),
                StrUtil.maxLength(command.itemDescription(), SUMMARY_MAX_LENGTH));
    }

    /**
     * 距任务创建时间的耗时
     *
     * @param start 创建时间
     * @return 毫秒数, 创建时间为空返回 0
     */
    private static long elapsedMs(LocalDateTime start) {
        return start == null ? 0L : Duration.between(start, LocalDateTime.now()).toMillis();
    }

    /**
     * 失败原因(供应商未给则按状态兜底)
     *
     * @param result 供应商结果
     * @return 展示文案
     */
    private String failMessage(AiImageDrawResult result) {
        return result.errorMsg() != null ? result.errorMsg() : result.status().getValue();
    }

    /**
     * 状态展示名
     *
     * @param status 任务状态
     * @return 展示名
     */
    private static String statusName(AiTaskStatus status) {
        return status != null ? status.getValue() : null;
    }

    /**
     * 任务实体 → 生图出参
     *
     * @param task 任务实体
     * @return 任务结果
     */
    private static AiImageTaskRes toRes(AiTaskDTO task) {
        List<String> resultUrls = task.getResultUrls();
        return new AiImageTaskRes(task.getTaskNo(), sceneOf(task.getScene()), task.getStatus(),
                statusName(task.getStatus()), resultUrls, task.getErrorMsg(), task.getCost(), task.getCreateTime());
    }

    /**
     * 场景代码 → 生图场景枚举
     *
     * @param sceneCode 场景代码
     * @return 生图场景, 非生图场景码返回 null
     */
    private static AiImageScene sceneOf(String sceneCode) {
        if (StrUtil.isBlank(sceneCode)) {
            return null;
        }
        for (AiImageScene it : AiImageScene.values()) {
            if (it.name().equals(sceneCode)) {
                return it;
            }
        }
        return null;
    }

    /**
     * 场景代码 → 场景展示名(写日志快照用)
     *
     * @param sceneCode 场景代码
     * @return 展示名, 非生图场景码返回原代码
     */
    private static String sceneValue(String sceneCode) {
        AiImageScene scene = sceneOf(sceneCode);
        return scene != null ? scene.getValue() : sceneCode;
    }

    /**
     * 提交结果
     *
     * @param providerTaskId 供应商任务号, 全失败为空
     * @param attempts       提交尝试次数
     */
    private record SubmitOutcome(Long providerTaskId, int attempts) {
    }
}
