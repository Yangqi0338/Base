package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiTokenApi;
import com.newzkl.platform.base.biz.user.facade.AiTokenFacade;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * AiTokenApi 实现（@RpcReference 调 biz-user 的 AiTokenFacade；单体走本地，拆服务自动切 Dubbo）
 *
 * <p>计费失败不阻断主流程，全部 catch 后打日志（宁可漏扣，不可断聊）。</p>
 *
 * @author KC
 */
@Slf4j
@Service
public class AiTokenApiImpl implements AiTokenApi {

    @RpcReference
    private AiTokenFacade aiTokenFacade;

    @Override
    public Long getRemaining(Long accountId) {
        try {
            return aiTokenFacade == null ? 0L : aiTokenFacade.getRemaining(accountId);
        } catch (Exception e) {
            log.warn("查询 AI Token 余额失败: accountId={}, {}", accountId, e.getMessage());
            return 0L;
        }
    }

    @Override
    public boolean hasEnough(Long accountId) {
        try {
            return aiTokenFacade != null && aiTokenFacade.hasEnough(accountId);
        } catch (Exception e) {
            log.warn("AI Token 预检失败（放行，事后扣费兜底）: accountId={}, {}", accountId, e.getMessage());
            return true;
        }
    }

    @Override
    public void consume(Long accountId, Long amount, String action, String remark) {
        try {
            if (aiTokenFacade != null) {
                aiTokenFacade.consume(accountId, amount, action, remark);
            }
        } catch (Exception e) {
            log.warn("AI Token 扣减失败: accountId={} amount={} action={}, {}", accountId, amount, action, e.getMessage());
        }
    }
}
