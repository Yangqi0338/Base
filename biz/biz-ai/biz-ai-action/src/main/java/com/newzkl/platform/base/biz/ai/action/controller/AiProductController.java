package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.biz.ai.domain.product.AiProductDomain;
import com.newzkl.platform.base.biz.ai.model.product.AiProductGenerateReq;
import com.newzkl.platform.base.biz.ai.model.product.AiProductGenerateRes;
import com.newzkl.platform.base.biz.ai.model.product.AiProductSubtitleParamsReq;
import com.newzkl.platform.base.biz.ai.model.product.AiProductSubtitleParamsRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 商品能力入口（供应商工作台）
 *
 * <p>当前提供商品标题生成与副标题/属性参数建议; 后续卖点、详情等能力在同一控制器下追加方法。
 * 本期不接计费与历史记忆</p>
 *
 * @author KC
 */
@RestController
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.SUPPLIER})
@RequestMapping("/ai/product")
public class AiProductController {

    private final AiProductDomain aiProductDomain;

    /**
     * 生成商品标题
     *
     * @param req 图片链接与补充要求
     * @return 3 条互不重复的推荐标题
     */
    @PostMapping("/title")
    @ApiPending
    public PlatformResult<AiProductGenerateRes> generateTitle(@Valid @RequestBody AiProductGenerateReq req) {
        requireAccountId();
        return PlatformResult.success(new AiProductGenerateRes(
                aiProductDomain.generateTitles(req.getImageUrls(), req.getPrompt())));
    }

    /**
     * 生成商品副标题与属性参数建议
     *
     * <p>只返回建议供前端填表，不落库；无法确认有效信息时返回空副标题与空参数</p>
     *
     * @param req 商品图、吊牌图与商品主标题
     * @return 副标题与属性参数建议
     */
    @PostMapping("/parse-params")
    @ApiPending
    public PlatformResult<AiProductSubtitleParamsRes> generateParams(
            @Valid @RequestBody AiProductSubtitleParamsReq req) {
        requireAccountId();
        return PlatformResult.success(aiProductDomain.generateParams(
                req.getImageUrls(), req.getTagImageUrls(), req.getMainTitle()));
    }

    /**
     * 取当前登录账号
     *
     * @return 账号 ID
     */
    private Long requireAccountId() {
        Long accountId = SecurityUtils.getAccountId();
        ThrowsException.isTrue(accountId == null, BaseErrorCode.USER_NOT_LOGIN.getCode(), "请先登录");
        return accountId;
    }
}
