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
     * 提交失败提示
     */
    private static final String MESSAGE_SUBMIT_FAILED = "模型调用失败，营销金已退回";

    /**
     * 生成超时提示
     */
    private static final String MESSAGE_TIMEOUT = "生成超时，营销金已退回";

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
    private final AiImageSettlementDomain settlement;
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
        AiTaskDTO task = buildTask(accountId, taskNo, req, command, quote);
        // 1) 落任务 + 预扣: 同一事务
        settlement.reserve(task, quote.revenue());
        // 2) 调供应商: 必须在事务外, 否则后续任何回滚都会吞掉供应商已受理的任务, 平台白付模型成本
        SubmitOutcome outcome = submit(command, accountId, taskNo, quote);
        if (outcome.providerTaskId() == null) {
            // 3) 置失败 + 返还: 同一事务, 且条件更新命中才返还
            settlement.failAndRefund(task, AiTaskStatus.FAILED, null, null, MESSAGE_SUBMIT_FAILED);
            return new AiImageGenerateRes(taskNo, AiTaskStatus.FAILED,
                    statusName(AiTaskStatus.FAILED), quote.revenue(), walletApi.marketingBalance(accountId),
                    MESSAGE_SUBMIT_FAILED);
        }
        if (!settlement.markGenerating(taskNo, outcome.providerTaskId(), outcome.attempts())) {
            // 供应商已受理但本地未落上供应商任务号: 该任务会被轮询判超时后返还, 平台损失一次模型成本
            log.error("生图任务提交后状态落库失败, 需人工核对 taskNo={} providerTaskId={}",
                    taskNo, outcome.providerTaskId());
        }
        return new AiImageGenerateRes(taskNo, AiTaskStatus.GENERATING,
                statusName(AiTaskStatus.GENERATING), quote.revenue(),
                walletApi.marketingBalance(accountId), null);
    }

    /**
     * 查询任务结果
     *
     * <p>只读本地任务表, 不直连供应商; 生成中任务的终态由轮询任务推进</p>
     *
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @return 任务结果
     */
    public AiImageTaskRes queryResult(Long accountId, String taskNo) {
        return toRes(requireTask(accountId, taskNo));
    }

    /**
     * 推进未完成任务
     *
     * <p>服务端主动轮询入口: 逐条回源供应商收敛终态; 仍未出图且已超过阈值判为超时, 置失败并返还营销金。
     * 单条异常只记日志, 不影响整批, 交由下一轮重试</p>
     *
     * @param limit          单轮最多处理条数
     * @param timeoutSeconds 未出图判定超时的秒数
     * @return 本轮进入终态的任务数
     */
    public int pollUnfinished(int limit, long timeoutSeconds) {
        List<AiTaskDTO> tasks = taskRepository.listUnfinished(BIZ_TYPE, limit);
        int finished = 0;
        for (AiTaskDTO task : tasks) {
            try {
                if (advance(task, timeoutSeconds)) {
                    finished++;
                }
            } catch (Exception e) {
                log.warn("生图任务推进失败 taskNo={}, {}", task.getTaskNo(), e.getMessage());
            }
        }
        return finished;
    }

    /**
     * 推进单条任务到下一步
     *
     * @param task           任务
     * @param timeoutSeconds 超时阈值(秒)
     * @return 是否已进入终态
     */
    private boolean advance(AiTaskDTO task, long timeoutSeconds) {
        // 已扣款但未提交成功(极端窗口): 无供应商任务号可回源, 超时即返还
        if (task.getProviderTaskId() == null) {
            return failWithTimeout(task, timeoutSeconds);
        }
        AiImageDrawResult result;
        try {
            result = providerApi.query(task.getProviderTaskId());
        } catch (Exception e) {
            log.warn("生图结果回源失败 taskNo={}, {}", task.getTaskNo(), e.getMessage());
            return false;
        }
        if (result.status() == AiImageDrawStatus.SUCCESS) {
            // TODO 存储平台 OSS 并加隐形水印 + 产出内容复审(过审才可上架): 当前直接回用供应商图片地址
            if (taskRepository.updateFinished(task.getTaskNo(), AiTaskStatus.SUCCESS, result.imageUrls(),
                    result.detailJson(), null) > 0) {
                recordFinal(task, AiTaskCallLogStatus.SUCCESS, null);
            }
            return true;
        }
        if (result.status() != AiImageDrawStatus.GENERATING) {
            String message = failMessage(result);
            if (settlement.failAndRefund(task, AiTaskStatus.FAILED, null, result.detailJson(), message)) {
                recordFinal(task, logStatus(result.status()), message);
            }
            return true;
        }
        // 供应商仍在生成: 超过阈值判超时, 否则留待下一轮
        return failWithTimeout(task, timeoutSeconds);
    }

    /**
     * 超时收尾: 置失败 + 返还营销金(仅一次) + 落超时日志
     *
     * @param task           任务
     * @param timeoutSeconds 超时阈值(秒)
     * @return 是否已进入终态
     */
    private boolean failWithTimeout(AiTaskDTO task, long timeoutSeconds) {
        if (!timedOut(task, timeoutSeconds)) {
            return false;
        }
        if (!settlement.failAndRefund(task, AiTaskStatus.FAILED, null, null, MESSAGE_TIMEOUT)) {
            // 已被并发流转抢先, 视为终态, 不重复返还
            return true;
        }
        recordFinal(task, AiTaskCallLogStatus.TIMEOUT, MESSAGE_TIMEOUT);
        log.warn("生图任务超时已返还 taskNo={} accountId={} cost={}",
                task.getTaskNo(), task.getAccountId(), task.getCost());
        return true;
    }

    /**
     * 任务是否超过未出图阈值
     *
     * @param task           任务
     * @param timeoutSeconds 超时阈值(秒)
     * @return 超过阈值返回 true
     */
    private static boolean timedOut(AiTaskDTO task, long timeoutSeconds) {
        return task.getCreateTime() != null
                && Duration.between(task.getCreateTime(), LocalDateTime.now()).getSeconds() >= timeoutSeconds;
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
     * 提交供应商
     *
     * <p>只在供应商明确拒绝(可确认未创建任务)时重试; 传输层异常(超时/连接)结果未知,
     * 重试会在供应商侧产生孤儿任务让平台白付成本, 故直接判失败</p>
     *
     * @param command   绘制指令
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @param quote     任务定价快照
     * @return 提交结果(供应商任务号 + 尝试次数)
     */
    private SubmitOutcome submit(AiImageDrawCommand command, Long accountId, String taskNo, AiImagePrice quote) {
        AiTaskCallLogContext logContext = attemptContext(command, accountId, taskNo, quote);
        int attempt = 0;
        while (attempt < SUBMIT_MAX_ATTEMPTS) {
            attempt++;
            long startMs = System.currentTimeMillis();
            Long providerTaskId = null;
            String errorMsg = null;
            boolean providerRejected = false;
            try {
                providerTaskId = providerApi.submit(command);
                if (providerTaskId == null) {
                    errorMsg = "供应商未返回任务号";
                    providerRejected = true;
                }
            } catch (BusinessException e) {
                // 供应商明确拒绝: 未创建任务, 可安全重试
                errorMsg = e.getMessage();
                providerRejected = true;
            } catch (Exception e) {
                // 结果未知: 可能已被受理并计费, 不可重试
                errorMsg = e.getMessage();
            }
            if (providerTaskId != null) {
                return new SubmitOutcome(providerTaskId, attempt);
            }
            log.warn("生图提交失败 taskNo={} attempt={} providerRejected={}, {}",
                    taskNo, attempt, providerRejected, errorMsg);
            recordAttempt(logContext, attempt, System.currentTimeMillis() - startMs, errorMsg);
            if (!providerRejected) {
                log.warn("生图提交结果未知, 停止重试以避孤儿任务 taskNo={}", taskNo);
                break;
            }
        }
        return new SubmitOutcome(null, attempt);
    }

    /**
     * 落一条调用尝试日志
     *
     * <p>日志属旁路审计, 落库失败只记日志, 不得影响资金链路</p>
     *
     * @param context    日志上下文
     * @param attempt    第几次尝试
     * @param durationMs 耗时
     * @param errorMsg   失败原因
     */
    private void recordAttempt(AiTaskCallLogContext context, int attempt, long durationMs, String errorMsg) {
        try {
            callLogDomain.recordAttempt(context, attempt, durationMs, errorMsg);
        } catch (Exception e) {
            log.warn("生图调用日志落库失败 taskNo={}, {}", context.taskNo(), e.getMessage());
        }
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
