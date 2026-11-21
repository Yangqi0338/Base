package com.newzkl.platform.base.biz.market.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.application.RedemptionCodeService;
import com.newzkl.platform.base.biz.market.domain.market.RedemptionCodeDomain;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeBatchQuery;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeQuery;
import com.newzkl.platform.base.biz.market.model.req.market.RedemptionCodeBatchCreateReq;
import com.newzkl.platform.base.biz.market.model.req.market.RedemptionCodeRedeemReq;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeBatchRes;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeExportRes;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeRedeemRes;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.EntitlementFree;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 兑换码控制器
 *
 * <p>平台侧管理批次与券码, 供应商与渠道商侧核销券码</p>
 */
@RestController
@RequestMapping("/market/redeemCode")
@RequiredArgsConstructor
@Slf4j
@FuncPermission(value = "兑换码", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.SUPPLIER,
        AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
public class RedemptionCodeController {

    private final RedemptionCodeDomain redemptionCodeDomain;

    private final RedemptionCodeService redemptionCodeService;

    /**
     * 创建兑换码批次
     *
     * @param req 批次创建入参
     * @return 空结果
     */
    @PostMapping("/batch/create")
    @FuncPermission(value = "创建兑换码批次", client = AccountEnum.Client.ADMIN)
    public PlatformResult<Void> create(@Validated @RequestBody RedemptionCodeBatchCreateReq req) {
        redemptionCodeDomain.create(req);
        return PlatformResult.success();
    }

    /**
     * 兑换码批次分页
     *
     * @param req 分页查询入参
     * @return 批次分页
     */
    @PostMapping("/batch/page")
    @FuncPermission(value = "兑换码批次分页", client = AccountEnum.Client.ADMIN)
    public PlatformResult<Page<RedemptionCodeBatchRes>> page(@Validated @RequestBody RedemptionCodeBatchQuery req) {
        return PlatformResult.success(redemptionCodeDomain.page(req));
    }

    /**
     * 兑换码批次详情
     *
     * @param id 批次ID
     * @return 批次详情
     */
    @GetMapping("/batch/detail")
    @FuncPermission(value = "兑换码批次详情", client = AccountEnum.Client.ADMIN)
    public PlatformResult<RedemptionCodeBatchRes> detail(@RequestParam("id") Long id) {
        return PlatformResult.success(redemptionCodeDomain.detail(id));
    }

    /**
     * 提前结束批次
     *
     * @param id 批次ID
     * @return 空结果
     */
    @PostMapping("/batch/end")
    @FuncPermission(value = "提前结束兑换码批次", client = AccountEnum.Client.ADMIN)
    public PlatformResult<Void> end(@RequestParam("id") Long id) {
        redemptionCodeDomain.end(id);
        return PlatformResult.success();
    }

    /**
     * 作废批次
     *
     * @param id 批次ID
     * @return 空结果
     */
    @PostMapping("/batch/cancel")
    @FuncPermission(value = "作废兑换码批次", client = AccountEnum.Client.ADMIN)
    public PlatformResult<Void> cancel(@RequestParam("id") Long id) {
        redemptionCodeDomain.cancel(id);
        return PlatformResult.success();
    }

    /**
     * 导出券码
     *
     * @param req 查询入参
     * @return 导出数据
     */
    @PostMapping("/batch/export")
    @FuncPermission(value = "导出兑换码", client = AccountEnum.Client.ADMIN)
    public PlatformResult<List<RedemptionCodeExportRes>> export(@Validated @RequestBody RedemptionCodeQuery req) {
        return PlatformResult.success(redemptionCodeDomain.export(req.getBatchId(), req.getState()));
    }

    /**
     * 批次下券码分页
     *
     * @param req 分页查询入参
     * @return 券码分页
     */
    @PostMapping("/code/page")
    @FuncPermission(value = "兑换码券码分页", client = AccountEnum.Client.ADMIN)
    public PlatformResult<Page<RedemptionCodeRes>> pageCodes(@Validated @RequestBody RedemptionCodeQuery req) {
        return PlatformResult.success(redemptionCodeDomain.pageCodes(req));
    }

    /**
     * 核销券码
     *
     * @param req 核销入参
     * @return 核销结果
     */
    @PostMapping("/redeem")
    @EntitlementFree
    @FuncPermission(value = "核销兑换码", client = {AccountEnum.Client.SUPPLIER, AccountEnum.Client.CHANNEL,
            AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<RedemptionCodeRedeemRes> redeem(@Validated @RequestBody RedemptionCodeRedeemReq req) {
        AccountInfo info = SecurityUtils.getInfo();
        String phone = info == null ? null : info.getPhone();
        return PlatformResult.success(redemptionCodeService.redeem(req.getCode(), SecurityUtils.getAccountId(),
                phone, SecurityUtils.getIdentity()));
    }
}
