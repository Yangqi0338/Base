package com.newzkl.platform.base.biz.ai.application.image.service.impl;

import com.newzkl.platform.base.biz.ai.application.image.service.AiImageService;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiComputeWalletApi;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeDeductCmd;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeRefundCmd;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeWallet;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeWalletRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;
import com.newzkl.platform.base.common.core.ai.config.AiProperties;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * AI 生图用例实现
 *
 * <p>消耗时序对齐 PRD §5.3: 余额判断不通过直接引导充值(不扣费不调模型),
 * 预扣即落扣减账(含冻结单价快照), 提交异常同步返还, 并发防超扣由钱包端口 DB 条件更新兜底</p>
 *
 * @author Reach
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiImageServiceImpl implements AiImageService {

    private final AiComputeWalletApi computeWalletApi;
    private final AiProperties aiProperties;

    @Override
    public AiComputeWalletRes wallet() {
        Long accountId = SecurityUtils.getAccountId();
        AiComputeWallet wallet = computeWalletApi.queryWallet(accountId);
        return new AiComputeWalletRes(wallet.balance(),
                aiProperties.getCompute().getImageCost(), aiProperties.getCompute().getVideoCost());
    }

    @Override
    public AiImageGenerateRes generate(AiImageGenerateReq req) {
        Long accountId = SecurityUtils.getAccountId();
        // TODO P1 生成前内容审核: 提示词模板 + 商品图先审后调, 审核不过终止且不扣费(PRD D5 复用既有审核)
        // TODO P1 商品图规格校验: JPG/PNG/WebP 且 ≤10MB
        int cost = aiProperties.getCompute().getImageCost();
        AiComputeWallet wallet = computeWalletApi.queryWallet(accountId);
        if (wallet.balance() < cost) {
            throw new PlatformException(BaseErrorCode.CUSTOM,
                    "算力余额不足(当前 " + wallet.balance() + ", 需 " + cost + "), 请充值后再试");
        }
        String remark = "AI生图预扣: 冻结成本快照 " + cost + " 算力, 场景 " + req.scene();
        computeWalletApi.deduct(new AiComputeDeductCmd(accountId, req.idempotentKey(), cost, remark));
        try {
            String imageUrl = invokeHuiwaPlaceholder(req);
            // TODO P1 成功回调后任务转终态(预扣即终态账, 不再另落扣减账); 产出内容复审过审才可上架
            // TODO P1 重生成/换场景 = 新任务重新走余额判断与预扣
            return new AiImageGenerateRes(req.idempotentKey(), true, false,
                    balanceOf(accountId), "生成成功: " + imageUrl);
        } catch (Exception e) {
            // 提交异常(无回调可达)→ 同步返还; 同幂等键重复返还由钱包端口幂等跳过
            computeWalletApi.refund(new AiComputeRefundCmd(accountId, req.idempotentKey(), cost,
                    "AI生图提交异常返还: " + e.getMessage()));
            log.warn("AI生图提交异常, 算力已返还: bizNo={}, reason={}", req.idempotentKey(), e.getMessage());
            return new AiImageGenerateRes(req.idempotentKey(), false, true,
                    balanceOf(accountId), "生图服务暂未开放, 算力已退回");
        }
    }

    /**
     * 绘蛙生图调用占位
     *
     * <p>TODO P1 对接绘蛙图生图(qwen-Image-3.0): 场景模板提示词 + 商品图经审核后提交,
     * 异步回调取结果; 本期未对接, 调用即视为提交异常触发同步返还</p>
     */
    private String invokeHuiwaPlaceholder(AiImageGenerateReq req) {
        throw new UnsupportedOperationException("绘蛙生图服务暂未对接");
    }

    /**
     * 查询供应商当前算力余额
     */
    private Integer balanceOf(Long accountId) {
        return computeWalletApi.queryWallet(accountId).balance();
    }
}
