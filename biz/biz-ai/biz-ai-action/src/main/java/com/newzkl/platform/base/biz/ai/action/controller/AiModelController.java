package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.model.AiModelConfigDomain;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.biz.ai.model.model.AiModelDetailQuery;
import com.newzkl.platform.base.biz.ai.model.model.AiModelPageQuery;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSaveReq;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneRes;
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
 * 平台 AI 模型及场景配置入口
 *
 * <p>平台侧维护模型主数据与各场景能力参数, 生图/生视频发起时按模型与场景取用</p>
 */
@RestController
@RequiredArgsConstructor
@RoleLimit(value = {AccountEnum.Identity.PLATFORM})
@RequestMapping("/ai/model")
public class AiModelController {

    private final AiModelConfigDomain domain;

    /**
     * 分页查询模型及场景配置
     *
     * @param query 查询条件
     * @return 模型分页
     */
    @PostMapping("/page")
    @ApiPending
    public PlatformResult<Page<AiModelConfigRes>> page(@Valid @RequestBody AiModelPageQuery query) {
        return PlatformResult.success(domain.page(query));
    }

    /**
     * 查询模型详情
     *
     * @param query 查询条件
     * @return 模型及场景配置
     */
    @PostMapping("/detail")
    public PlatformResult<AiModelConfigRes> detail(@Valid @RequestBody AiModelDetailQuery query) {
        return PlatformResult.success(domain.detail(query.getModelId()));
    }

    /**
     * 查询全部 AI 使用场景
     *
     * @return 场景字典, 供模型与提示词配置关联场景时选择
     */
    @PostMapping("/scene/list")
    @ApiPending
    public PlatformResult<List<AiModelSceneRes>> sceneList() {
        return PlatformResult.success(domain.sceneList());
    }

    /**
     * 保存模型及场景配置
     *
     * <p>按模型编码合并保存: 场景逐条合并, 未提交的场景保持不变, 停用场景传 enabled=false</p>
     *
     * @param req 保存请求
     * @return 模型 ID
     */
    @PostMapping("/save")
    @ApiPending
    public PlatformResult<Long> save(@Valid @RequestBody AiModelSaveReq req) {
        return PlatformResult.success(domain.save(req));
    }
}