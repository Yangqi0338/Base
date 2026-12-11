package com.newzkl.platform.base.biz.content.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.facade.model.MaterialVideoVO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.query.MaterialSpuStatQuery;
import com.newzkl.platform.base.biz.content.model.req.*;
import com.newzkl.platform.base.biz.content.model.req.command.SpuVideoUnbindCommand;
import com.newzkl.platform.base.biz.content.model.res.MaterialBizRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialCapacityRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialSpuStatRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialUploadRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
@RequestMapping("/material")
public class MaterialController {

    private final MaterialDomain materialDomain;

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
        return PlatformResult.success(materialDomain.upload(SecurityUtils.getAccountId(), req));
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
        return PlatformResult.success(materialDomain.uploadSpuVideo(SecurityUtils.getAccountId(), req));
    }

    /**
     * 分页查询素材
     *
     * @param query 媒体类型与分页条件
     * @return 素材分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<MaterialRes>> page(@Valid @RequestBody MaterialQuery query) {
        query.setAccountId(SecurityUtils.getAccountId());
        return PlatformResult.success(materialDomain.page(query));
    }

    /**
     * 业务素材分页 (素材 + 关联商品平展)
     *
     * @param query 媒体类型、业务类型与分页条件; bizType 必填
     * @return 业务素材分页
     */
    @PostMapping("/businessPage")
    public PlatformResult<Page<MaterialBizRes>> businessPage(@Valid @RequestBody MaterialQuery query) {
        return PlatformResult.success(materialDomain.businessPage(SecurityUtils.getAccountId(), query));
    }

    /**
     * 查询素材详情
     *
     * @param req 素材业务号
     * @return 当前账号的素材详情
     */
    @PostMapping("/detail")
    public PlatformResult<MaterialRes> detail(@Valid @RequestBody MaterialNoReq req) {
        MaterialQuery query = new MaterialQuery();
        query.setAccountId(SecurityUtils.getAccountId());
        query.setMaterialNo(req.getMaterialNo());
        return PlatformResult.success(materialDomain.detail(query));
    }

    /**
     * 编辑素材
     *
     * @param req 素材业务号与编辑内容
     * @return 是否编辑成功
     */
    @PostMapping("/edit")
    public PlatformResult<Boolean> edit(@Valid @RequestBody MaterialEditReq req) {
        materialDomain.edit(SecurityUtils.getAccountId(), req);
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
        materialDomain.delete(SecurityUtils.getAccountId(), req.getMaterialNoList());
        return PlatformResult.success(Boolean.TRUE);
    }

    /**
     * 批量移动普通素材到其他文件夹
     *
     * @param req 素材业务号列表与目标文件夹
     * @return 是否移动成功
     */
    @PostMapping("/move")
    public PlatformResult<Boolean> move(@Valid @RequestBody MaterialMoveReq req) {
        materialDomain.move(SecurityUtils.getAccountId(), req.getMaterialNoList(), req.getFolderId());
        return PlatformResult.success(Boolean.TRUE);
    }

    /**
     * 查询素材库容量
     *
     * @return 已用条数与容量上限
     */
    @PostMapping("/capacity")
    public PlatformResult<MaterialCapacityRes> capacity() {
        return PlatformResult.success(materialDomain.capacity(SecurityUtils.getAccountId()));
    }

    /**
     * 统计普通素材关联的商品
     *
     * @param query 媒体类型、文件夹与返回数量
     * @return 前 N 个商品及数量、全部关联商品主键
     */
    @PostMapping("/spuStat")
    public PlatformResult<MaterialSpuStatRes> spuStat(@Valid @RequestBody MaterialSpuStatQuery query) {
        return PlatformResult.success(materialDomain.spuStat(SecurityUtils.getAccountId(), query));
    }

    /**
     * 解除视频素材与商品的关联
     *
     * @param req 素材业务号与商品主键列表
     * @return 是否成功
     */
    @PostMapping("/spuVideo/unbind")
    public PlatformResult<Boolean> unbindSpuVideo(@Valid @RequestBody SpuVideoUnbindCommand req) {
        materialDomain.unbindSpuVideos(SecurityUtils.getAccountId(), req.materialNo(), req.spuIdList());
        return PlatformResult.success(Boolean.TRUE);
    }

    /**
     * 查询商品（SPU）绑定的营销视频
     *
     * @param spuId SPU 主键
     * @return 营销视频列表
     */
    @GetMapping("/listSpuVideos/{spuId}")
    public PlatformResult<List<MaterialVideoVO>> listSpuVideos(@PathVariable Long spuId) {
        return PlatformResult.success(materialDomain.listSpuVideos(spuId));
    }
}
