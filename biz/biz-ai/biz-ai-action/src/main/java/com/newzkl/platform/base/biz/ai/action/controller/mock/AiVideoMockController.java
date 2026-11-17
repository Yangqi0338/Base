package com.newzkl.platform.base.biz.ai.action.controller.mock;

import com.newzkl.platform.base.biz.ai.application.video.service.AiVideoService;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 视频临时联调入口
 *
 * <p>TODO 临时联调代码, 联调完成后删除; 开启 {@code platform.ai.video.mock-enabled=true} 后
 * 提供手动推进任务入口, 便于一次跑完生成、转存素材与关联商品</p>
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/ai/video/mock")
@RoleLimit(client = {AccountEnum.Client.SUPPLIER})
@ConditionalOnProperty(prefix = "platform.ai.video", name = "mock-enabled", havingValue = "true")
public class AiVideoMockController {

    /**
     * 单次推进任务数
     */
    private static final int BATCH_SIZE = 20;

    private final AiVideoService service;

    /**
     * 手动推进未完成的视频任务
     *
     * @return 本轮进入终态或转存阶段的任务数
     */
    @PostMapping("/advance")
    public PlatformResult<Integer> advance() {
        return PlatformResult.success(service.pollUnfinished(BATCH_SIZE));
    }
}
