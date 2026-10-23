package com.newzkl.platform.base.biz.content.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.action.config.BannerProperties;
import com.newzkl.platform.base.biz.content.domain.service.BannerDomain;
import com.newzkl.platform.base.biz.content.model.banner.query.BannerPageQuery;
import com.newzkl.platform.base.biz.content.model.banner.query.BannerQuery;
import com.newzkl.platform.base.biz.content.model.banner.req.BannerReq;
import com.newzkl.platform.base.biz.content.model.banner.res.BannerRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 平台-轮播图
 *
 * @author KC
 */
@RestController
@RequestMapping("/admin/banner")
@RequiredArgsConstructor
@FuncPermission("平台-轮播图")
public class BannerController {

    private final BannerDomain bannerDomain;
    private final BannerProperties bannerProperties;

    /**
     * 新增轮播图
     *
     * @param req 轮播图入参
     * @return 空结果
     */
    @PostMapping("/create")
    @FuncPermission("新增轮播图")
    public PlatformResult<Void> create(@Valid @RequestBody BannerReq req) {
        bannerDomain.createBanner(req, bannerProperties.maxEnabledCount(req.getBizType()));
        return PlatformResult.success();
    }

    /**
     * 修改轮播图
     *
     * @param req 轮播图入参(含主键ID)
     * @return 空结果
     */
    @PostMapping("/update")
    @FuncPermission("修改轮播图")
    public PlatformResult<Void> update(@Valid @RequestBody BannerReq req) {
        bannerDomain.updateBanner(req, bannerProperties.maxEnabledCount(req.getBizType()));
        return PlatformResult.success();
    }

    /**
     * 删除轮播图
     *
     * @param id 主键ID
     * @return 空结果
     */
    @GetMapping("/delete")
    @FuncPermission("删除轮播图")
    public PlatformResult<Void> delete(@RequestParam Long id) {
        bannerDomain.deleteBanner(id);
        return PlatformResult.success();
    }

    /**
     * 查询轮播图详情
     *
     * @param id 主键ID
     * @return 轮播图出参
     */
    @GetMapping("/get")
    public PlatformResult<BannerRes> get(@RequestParam Long id) {
        return PlatformResult.success(bannerDomain.getBanner(id));
    }

    /**
     * 分页查询轮播图
     *
     * @param query 分页查询条件
     * @return 轮播图分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<BannerRes>> page(@RequestBody BannerPageQuery query) {
        return PlatformResult.success(bannerDomain.getBannerPage(query));
    }

    /**
     * 查询已启用轮播图
     *
     * @param query 业务类型查询条件
     * @return 已启用轮播图列表
     */
    @PostMapping("/list")
    public PlatformResult<List<BannerRes>> list(@Valid @RequestBody BannerQuery query) {
        return PlatformResult.success(bannerDomain.listEnabled(query.getBizType(),
                bannerProperties.maxEnabledCount(query.getBizType())));
    }
}
