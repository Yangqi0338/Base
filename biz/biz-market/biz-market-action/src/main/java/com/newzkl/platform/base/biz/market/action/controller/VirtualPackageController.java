package com.newzkl.platform.base.biz.market.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.market.VirtualPackageDomain;
import com.newzkl.platform.base.biz.market.model.query.market.VirtualPackageQuery;
import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageCreateReq;
import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageStateReq;
import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageUpdateReq;
import com.newzkl.platform.base.biz.market.model.vo.market.VirtualPackageRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.EntitlementFree;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 通用套餐控制器
 *
 * <p>席位 / 算力 / 上链次数三类套餐共用; 平台侧负责配置, 供应商与渠道商侧按可售身份查询</p>
 */
@RestController
@RequestMapping("/market/virtualPackage")
@RequiredArgsConstructor
@Slf4j
@FuncPermission(value = "通用套餐", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.SUPPLIER,
        AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
public class VirtualPackageController {

    private final VirtualPackageDomain virtualPackageDomain;

    /**
     * 平台套餐分页
     *
     * @param req 分页查询入参
     * @return 套餐分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<VirtualPackageRes>> page(@Validated @RequestBody VirtualPackageQuery req) {
        return PlatformResult.success(virtualPackageDomain.page(req));
    }

    /**
     * 平台套餐详情
     *
     * @param id 套餐ID
     * @return 套餐详情
     */
    @GetMapping("/detail")
    public PlatformResult<VirtualPackageRes> detail(@RequestParam("id") Long id) {
        return PlatformResult.success(virtualPackageDomain.detail(id));
    }

    /**
     * 新增套餐
     *
     * @param req 新增入参
     * @return 空结果
     */
    @PostMapping("/create")
    @FuncPermission(value = "新增通用套餐", client = AccountEnum.Client.ADMIN)
    public PlatformResult<Void> create(@Validated @RequestBody VirtualPackageCreateReq req) {
        virtualPackageDomain.create(req);
        return PlatformResult.success();
    }

    /**
     * 修改套餐
     *
     * @param req 修改入参
     * @return 空结果
     */
    @PostMapping("/update")
    @FuncPermission(value = "修改通用套餐", client = AccountEnum.Client.ADMIN)
    public PlatformResult<Void> update(@Validated @RequestBody VirtualPackageUpdateReq req) {
        virtualPackageDomain.update(req);
        return PlatformResult.success();
    }

    /**
     * 启停套餐
     *
     * <p>删除即停用: 不物理删除套餐数据</p>
     *
     * @param req 启停入参
     * @return 空结果
     */
    @PostMapping("/state")
    @FuncPermission(value = "启停通用套餐", client = AccountEnum.Client.ADMIN)
    public PlatformResult<Void> changeState(@Validated @RequestBody VirtualPackageStateReq req) {
        virtualPackageDomain.changeState(req);
        return PlatformResult.success();
    }

    /**
     * 供应商/渠道商可售套餐分页
     *
     * @param req 分页查询入参
     * @return 可售套餐分页
     */
    @PostMapping("/salePage")
    @EntitlementFree
    @FuncPermission(value = "查询可售通用套餐", client = {AccountEnum.Client.SUPPLIER, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Page<VirtualPackageRes>> salePage(@Validated @RequestBody VirtualPackageQuery req) {
        req.setIdentity(SecurityUtils.getIdentity());
        req.setAccountId(SecurityUtils.getAccountId());
        req.setState(CommonEnum.YesOrNo.YES);
        return PlatformResult.success(virtualPackageDomain.salePage(req));
    }

    /**
     * 供应商/渠道商可售套餐详情
     *
     * @param id 套餐ID
     * @return 套餐详情
     */
    @GetMapping("/saleDetail")
    @EntitlementFree
    @FuncPermission(value = "查询可售通用套餐", client = {AccountEnum.Client.SUPPLIER, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<VirtualPackageRes> saleDetail(@RequestParam("id") Long id) {
        return PlatformResult.success(virtualPackageDomain.saleDetail(id, SecurityUtils.getAccountId(),
                SecurityUtils.getIdentity()));
    }
}
