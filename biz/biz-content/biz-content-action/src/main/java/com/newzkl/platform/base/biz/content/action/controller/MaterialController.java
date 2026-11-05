package com.newzkl.platform.base.biz.content.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.application.material.service.MaterialService;
import com.newzkl.platform.base.biz.content.model.res.MaterialBizRes;
import com.newzkl.platform.base.biz.content.model.req.MaterialEditReq;
import com.newzkl.platform.base.biz.content.model.req.MaterialNoListReq;
import com.newzkl.platform.base.biz.content.model.req.MaterialNoReq;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.res.MaterialRes;
import com.newzkl.platform.base.biz.content.model.req.MaterialUploadReq;
import com.newzkl.platform.base.biz.content.model.res.MaterialUploadRes;
import com.newzkl.platform.base.biz.content.model.req.SpuVideoUploadReq;
import com.newzkl.platform.base.biz.content.model.req.ProjectVideoUploadReq;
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
     * 查询、编辑与删除只作用于当前账号的素材, 下载直接使用素材地址</p>
 *
 * <p>上传单一入口覆盖本地与 AI 生成两种来源: 请求携带来源业务号即按 AI 生成登记</p>
 *
 * @author Reach
 */
@RestController
@RequiredArgsConstructor
@RoleLimit(value = {AccountEnum.Identity.SUPPLIER})
@RequestMapping("/material")
public class MaterialController {

    private final MaterialService materialService;

    /**
     * 上传素材（图片或视频, 按媒体类型区分）
     *
     * <p>本地与 AI 生成共用本入口, 来源由请求是否携带来源业务号决定</p>
     *
     * @param req 上传请求
     * @return 成功与失败明细
     */
    @PostMapping("/upload")
    public PlatformResult<MaterialUploadRes> upload(@Valid @RequestBody MaterialUploadReq req) {
        return PlatformResult.success(materialService.upload(requireAccountId(), req));
    }

    /**
     * 上传商品短视频素材
     *
     * <p>媒体类型固定为视频、来源固定为商品短视频; 请求中的 mediaType 与 sourceBizNo 不生效</p>
     *
     * @param req 上传请求
     * @return 成功与失败明细, 成功项含素材主键供 SPU 绑定
     */
    @PostMapping("/spuVideo/upload")
    public PlatformResult<MaterialUploadRes> uploadSpuVideo(@Valid @RequestBody SpuVideoUploadReq req) {
        return PlatformResult.success(materialService.uploadSpuVideo(requireAccountId(), req));
    }

    /**
     * 上传项目视频素材
     *
     * <p>媒体类型固定为视频、来源固定本地上传、业务类型固定项目视频;
     * 请求携带项目主键与单条视频, 登记素材并写项目视频关联</p>
     *
     * @param req 上传请求
     * @return 成功与失败明细
     */
    @PostMapping("/projectVideo/upload")
    public PlatformResult<MaterialUploadRes> uploadProjectVideo(@Valid @RequestBody ProjectVideoUploadReq req) {
        return PlatformResult.success(materialService.uploadProjectVideo(requireAccountId(), req));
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
     * 业务素材分页 (素材 + 关联商品平展)
     *
     * @param query 媒体类型、业务类型与分页条件; bizType 必填
     * @return 业务素材分页
     */
    @PostMapping("/businessPage")
    public PlatformResult<Page<MaterialBizRes>> businessPage(@Valid @RequestBody MaterialQuery query) {
        return PlatformResult.success(materialService.businessPage(requireAccountId(), query));
    }

    /**
     * 查询素材详情
     *
     * @param req 素材业务号
     * @return 当前账号的素材详情
     */
    @PostMapping("/detail")
    public PlatformResult<MaterialRes> detail(@Valid @RequestBody MaterialNoReq req) {
        return PlatformResult.success(materialService.detail(requireAccountId(), req.getMaterialNo()));
    }

    /**
     * 编辑素材
     *
     * @param req 素材业务号与编辑内容
     * @return 是否编辑成功
     */
    @PostMapping("/edit")
    public PlatformResult<Boolean> edit(@Valid @RequestBody MaterialEditReq req) {
        materialService.edit(requireAccountId(), req);
        return PlatformResult.success(Boolean.TRUE);
    }

    /**
     * 批量删除素材
     *
     * @param req 素材业务号列表
     * @return 是否删除成功
     */
    @PostMapping("/delete")
    public PlatformResult<Boolean> delete(@Valid @RequestBody MaterialNoListReq req) {
        materialService.delete(requireAccountId(), req.getMaterialNoList());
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
