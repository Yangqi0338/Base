package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.biz.ai.domain.pricing.AiMediaPriceDomain;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 平台 AI 图片与视频价格管理入口
 */
@RestController
@RequiredArgsConstructor
@RoleLimit(value = {AccountEnum.Identity.PLATFORM})
@RequestMapping("/ai/media-price")
public class AiMediaPriceController {

    private final AiMediaPriceDomain domain;

    /**
     * 查询全部价格档位
     *
     * @return 各档价格
     */
    @PostMapping("/list")
    public PlatformResult<List<AiMediaPriceDTO>> list() {
        return PlatformResult.success(domain.list());
    }

    /**
     * 保存一个价格档位
     *
     * @param price 价格配置
     * @return 更新结果
     */
    @PostMapping("/save")
    public PlatformResult<Void> save(@Valid @RequestBody AiMediaPriceDTO price) {
        domain.save(price);
        return PlatformResult.success(null);
    }
}
