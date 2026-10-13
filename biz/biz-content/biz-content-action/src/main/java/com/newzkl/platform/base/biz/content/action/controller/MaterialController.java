package com.newzkl.platform.base.biz.content.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.application.material.service.MaterialService;
import com.newzkl.platform.base.biz.content.model.material.MaterialNoReq;
import com.newzkl.platform.base.biz.content.model.material.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.material.MaterialRes;
import com.newzkl.platform.base.biz.content.model.material.MaterialUploadReq;
import com.newzkl.platform.base.biz.content.model.material.MaterialUploadRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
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
 * 供应商素材库入口
 *
 * <p>素材为供应商私有资源: 前端直传平台存储后提交素材地址, 后端回读校验后按账号隔离登记;
 * 查询与删除只作用于当前账号的素材, 下载直接使用素材地址</p>
 *
 * <p>迁移自 biz-ai 模块的 {@code MaterialController}, 端点路径与 HTTP 方法逐字保留</p>
 *
 * @author Reach
 */
@RestController
@RequiredArgsConstructor
@RoleLimit(value = {AccountEnum.Identity.SUPPLIER})
@RequestMapping("/ai/material")
public class MaterialController {

    private final MaterialService materialService;

    /**
     * 上传素材（图片或视频, 按媒体类型区分）
     *
     * @param req 上传请求
     * @return 成功与失败明细
     */
    @PostMapping("/upload")
    public PlatformResult<MaterialUploadRes> upload(@Valid @RequestBody MaterialUploadReq req) {
        return PlatformResult.success(materialService.upload(requireAccountId(), req));
    }

    /**
     * 导入 AI 生成素材（创作记录转入）
     *
     * <p>与上传口径一致, 来源固定登记为 AI 生成</p>
     *
     * @param req 导入请求
     * @return 成功与失败明细
     */
    @PostMapping("/import")
    public PlatformResult<MaterialUploadRes> importAi(@Valid @RequestBody MaterialUploadReq req) {
        return PlatformResult.success(materialService.importAi(requireAccountId(), req));
    }

    /**
     * 分页查询素材
     *
     * @param query 媒体类型与分页条件
     * @return 素材分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<MaterialRes>> page(@Valid @RequestBody MaterialQuery query) {
        return PlatformResult.success(materialService.page(requireAccountId(), query));
    }

    /**
     * 删除素材
     *
     * @param req 素材业务号
     * @return 是否删除成功
     */
    @PostMapping("/delete")
    public PlatformResult<Boolean> delete(@Valid @RequestBody MaterialNoReq req) {
        materialService.delete(requireAccountId(), req.getMaterialNo());
        return PlatformResult.success(Boolean.TRUE);
    }

    /**
     * 取当前登录账号
     *
     * @return 账号 ID
     */
    private Long requireAccountId() {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            throw new BusinessException(BaseErrorCode.USER_NOT_LOGIN, "请先登录");
        }
        return accountId;
    }
}