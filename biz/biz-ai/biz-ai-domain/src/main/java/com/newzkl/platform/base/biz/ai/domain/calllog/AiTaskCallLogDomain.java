package com.newzkl.platform.base.biz.ai.domain.calllog;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AccountBriefApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskCallLogRepository;
import com.newzkl.platform.base.biz.ai.model.calllog.AiTaskCallLogDTO;
import com.newzkl.platform.base.biz.ai.model.calllog.AiTaskCallLogQuery;
import com.newzkl.platform.base.biz.ai.model.calllog.AiTaskCallLogRes;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * AI 调用日志领域服务
 *
 * <p>写入侧对外只暴露"调用尝试/调用终态"两个语义化入口, 流水号、调用时间、重试标记等
 * 日志自身规则在此收敛, 业务领域只传上下文; 查询侧面向平台运营, 按页回填账号名称与场景展示名</p>
 */
@Service
@RequiredArgsConstructor
public class AiTaskCallLogDomain {

    private final AiTaskCallLogRepository repository;
    private final AccountBriefApi accountBriefApi;

    /**
     * 记录一次调用尝试失败
     *
     * @param context    调用日志上下文
     * @param attempt    第几次尝试(从 1 开始)
     * @param durationMs 本次耗时(毫秒)
     * @param errorMsg   失败原因
     */
    public void recordAttempt(AiTaskCallLogContext context, int attempt, long durationMs, String errorMsg) {
        record(context, AiEnum.TaskCallLogStatus.FAILED, attempt, durationMs, errorMsg);
    }

    /**
     * 记录一次发起前被拦截
     *
     * <p>请求在触达供应商前被参数/配置/余额等校验拦下, 未产生真实调用, 成本与营收均为 0</p>
     *
     * @param context  调用日志上下文
     * @param errorMsg 拦截原因
     */
    public void recordRejected(AiTaskCallLogContext context, String errorMsg) {
        record(context, AiEnum.TaskCallLogStatus.FAILED, 1, 0L, errorMsg);
    }

    /**
     * 记录调用终态
     *
     * @param context    调用日志上下文
     * @param status     终态(成功/失败/超时/审核拦截)
     * @param attempt    第几次尝试(从 1 开始)
     * @param durationMs 总耗时(毫秒)
     * @param errorMsg   失败原因
     */
    public void recordFinal(AiTaskCallLogContext context, AiEnum.TaskCallLogStatus status, int attempt,
                            long durationMs, String errorMsg) {
        record(context, status, attempt, durationMs, errorMsg);
    }

    /**
     * 落一条调用流水(流水号与调用时间在此生成)
     *
     * @param context    调用日志上下文
     * @param status     调用状态
     * @param attempt    第几次尝试
     * @param durationMs 耗时
     * @param errorMsg   失败原因
     */
    private void record(AiTaskCallLogContext context, AiEnum.TaskCallLogStatus status, int attempt,
                        long durationMs, String errorMsg) {
        AiTaskCallLogDTO log = new AiTaskCallLogDTO();
        log.setCallNo(String.valueOf(SnowflakeGenerator.getSnowflakeId()));
        log.setCreateTime(LocalDateTime.now());
        log.setBizType(context.getBizType());
        log.setAccountId(context.getAccountId());
        log.setTaskNo(context.getTaskNo());
        log.setScene(context.getScene());
        log.setSceneName(context.getSceneName());
        log.setModel(context.getModel());
        log.setStatus(status);
        log.setAttempt(attempt);
        log.setRetried(attempt > 1);
        log.setDurationMs(durationMs);
        log.setModelCost(context.getModelCost());
        log.setRevenue(context.getRevenue());
        log.setQuantity(context.getQuantity());
        log.setProviderTaskId(context.getProviderTaskId());
        log.setErrorCode(context.getErrorCode());
        log.setErrorMsg(errorMsg);
        log.setTraceId(context.getTraceId());
        log.setRequestSummary(context.getRequestSummary());
        repository.save(log);
    }

    /**
     * 运营侧分页查询调用日志
     *
     * @param query 查询条件
     * @return 日志分页(含账号名称与场景展示名)
     */
    public Page<AiTaskCallLogRes> page(AiTaskCallLogQuery query) {
        Page<AiTaskCallLogDTO> dtoPage = repository.page(query);
        List<AiTaskCallLogRes> records = dtoPage.getRecords().stream()
                .map(AiTaskCallLogDomain::toRes)
                .collect(Collectors.toList());
        fillAccountName(records);

        Page<AiTaskCallLogRes> resPage = new Page<>(dtoPage.getCurrent(), dtoPage.getSize(), dtoPage.getTotal());
        resPage.setRecords(records);
        return resPage;
    }

    /**
     * 按页批量回填账号名称
     *
     * @param records 当前页日志
     */
    private void fillAccountName(List<AiTaskCallLogRes> records) {
        List<Long> accountIds = records.stream().map(AiTaskCallLogRes::getAccountId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(accountIds)) {
            return;
        }
        Map<Long, String> nameMap = accountBriefApi.accountNameByIds(accountIds);
        if (nameMap.isEmpty()) {
            return;
        }
        records.forEach(record -> record.setAccountName(nameMap.get(record.getAccountId())));
    }

    /**
     * 日志持久化数据 → 查询结果
     *
     * @param log 调用日志
     * @return 查询结果
     */
    private static AiTaskCallLogRes toRes(AiTaskCallLogDTO log) {
        AiTaskCallLogRes res = new AiTaskCallLogRes();
        res.setId(log.getId());
        res.setCallNo(log.getCallNo());
        res.setTaskNo(log.getTaskNo());
        res.setBizType(log.getBizType());
        res.setBizTypeName(log.getBizType() != null ? log.getBizType().getValue() : null);
        res.setAccountId(log.getAccountId());
        res.setScene(log.getScene());
        res.setSceneName(log.getSceneName());
        res.setModel(log.getModel());
        res.setStatus(log.getStatus());
        res.setStatusName(log.getStatus() != null ? log.getStatus().getValue() : null);
        res.setRetried(log.getRetried());
        res.setAttempt(log.getAttempt());
        res.setDurationMs(log.getDurationMs());
        res.setModelCost(log.getModelCost());
        res.setRevenue(log.getRevenue());
        res.setQuantity(log.getQuantity());
        res.setErrorMsg(log.getErrorMsg());
        res.setErrorCode(log.getErrorCode());
        res.setTraceId(log.getTraceId());
        res.setRequestSummary(log.getRequestSummary());
        res.setCreateTime(log.getCreateTime());
        return res;
    }
}
