package com.newzkl.platform.base.biz.supplier.action.controller;

import com.newzkl.platform.base.biz.supplier.domain.SupplierDomain;
import com.newzkl.platform.base.biz.supplier.model.dto.SupplierDTO;
import com.newzkl.platform.base.biz.supplier.model.req.SupplierCmd;
import com.newzkl.platform.base.biz.supplier.model.req.SupplierReq;
import com.newzkl.platform.base.biz.supplier.model.res.SupplierRes;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


/**
 * 供应商接口
 *
 * <p>原 biz-account SupplierController 的接口已迁移到供应商域，路径保持兼容。</p>
 *
 * @author KC
 */
@RestController
@RequestMapping("/user/supplier")
@RequiredArgsConstructor
@FuncPermission("用户-供应商")
public class SupplierController {

    private final SupplierDomain supplierDomain;

    /**
     * 供应商修改
     *
     * <p>供应商端强制改写为当前登录账号。</p>
     *
     * @param edit 供应商修改请求
     * @return 空结果
     */
    @PostMapping("/supplierBaseEdit")
    @FuncPermission("供应商修改")
    @ApiPending
    public PlatformResult<Void> supplierEdit(@Validated @RequestBody SupplierReq edit) {
        if (AccountEnum.Identity.SUPPLIER == SecurityUtils.getIdentity()) {
            edit.setId(SecurityUtils.getAccountId());
        }
        supplierDomain.supplierEdit(edit);
        return PlatformResult.success();
    }

    /**
     * 供应商纯净详情
     *
     * @param id 供应商账号 ID，不传取当前登录账号
     * @return 供应商纯净视图
     */
    @GetMapping("/base")
    @ApiPending
    public PlatformResult<SupplierDTO> supplierBase(@RequestParam(value = "id", required = false) Long id) {
        return PlatformResult.success(supplierDomain.supplierBase(resolveSupplierId(id)));
    }

    /**
     * 供应商聚合详情
     *
     * @param id 供应商账号 ID，不传取当前登录账号
     * @return 供应商聚合视图
     */
    @GetMapping("/supplier")
    public PlatformResult<SupplierRes> supplier(@RequestParam(value = "id", required = false) Long id) {
        return PlatformResult.success(supplierDomain.supplierDetail(resolveSupplierId(id)));
    }

    /**
     * 获取供应商转出限额
     *
     * @return 转出限额
     */
    @GetMapping("/limitAmount")
    public PlatformResult<Money> limitAmount() {
        SupplierDTO supplier = supplierDomain.supplierBase(SecurityUtils.getAccountId());
        if (supplier == null) {
            return PlatformResult.success(Money.nullVal());
        }
        return PlatformResult.success(supplier.getPeriodSetConfig().getLimitAmount());
    }

    /**
     * 设置供应商账期
     *
     * @param periodSet 账期设置入参
     * @return 空结果
     */
    @PostMapping("/periodSet")
    @FuncPermission("设置供应商账期")
    public PlatformResult<Void> periodSet(@Validated @RequestBody SupplierCmd.PeriodSet periodSet) {
        supplierDomain.periodSet(resolveSupplierId(periodSet.getId()), periodSet.getPeriodSetConfig());
        return PlatformResult.success();
    }

    /**
     * 供应商账期信息
     *
     * @param idCommand 供应商 ID 入参
     * @return 账期配置
     */
    @PostMapping("/periodInfo")
    public PlatformResult<SettlementConfigVO> periodInfo(@RequestBody IdCommand idCommand) {
        SupplierDTO supplier = supplierDomain.supplierBase(resolveSupplierId(idCommand.getId()));
        return PlatformResult.success(supplier == null ? null : supplier.getPeriodSetConfig());
    }

    /**
     * 供应商应付金额设置
     *
     * @param set 应付保证金设置入参
     * @return 空结果
     */
    @PostMapping("/shouldPromisePayAmountSet")
    @FuncPermission("供应商应付金额设置")
    public PlatformResult<Void> shouldPromisePayAmountSet(
            @Validated @RequestBody SupplierCmd.ShouldPromisePayAmountSet set) {
        supplierDomain.shouldPromisePayAmountSet(resolveSupplierId(set.getId()),
                set.getShouldPromisePayAmount(), set.getPromisePayConfig());
        return PlatformResult.success();
    }

    /**
     * 供应商应付金额信息
     *
     * @param idCommand 供应商 ID 入参
     * @return 应付保证金金额
     */
    @PostMapping("/shouldPromisePayAmountInfo")
    public PlatformResult<Money> shouldPromisePayAmountInfo(@RequestBody IdCommand idCommand) {
        SupplierDTO supplier = supplierDomain.supplierBase(resolveSupplierId(idCommand.getId()));
        return PlatformResult.success(supplier == null ? null : supplier.getShouldPromisePayAmount());
    }

    /**
     * 添加供应商行业
     *
     * @param addIndustry 行业追加入参
     * @return 空结果
     */
    @PostMapping("/addIndustry")
    @FuncPermission("添加供应商行业")
    public PlatformResult<Void> addIndustry(@Validated @RequestBody SupplierCmd.AddIndustry addIndustry) {
        addIndustry.setAccountId(SecurityUtils.getAccountId());
        supplierDomain.addIndustry(addIndustry.getAccountId(), addIndustry.getIndustryId());
        return PlatformResult.success();
    }

    /**
     * 解析供应商 ID
     *
     * <p>平台端可通过 id 操作指定供应商，其余身份强制当前登录账号，防越权。</p>
     *
     * @param requestId 请求指定 ID
     * @return 供应商账号 ID
     */
    private Long resolveSupplierId(Long requestId) {
        if (AccountEnum.Client.ADMIN != SecurityUtils.getClient()) {
            return SecurityUtils.getAccountId();
        } else if (requestId != null) {
            return requestId;
        } else {
            return ThrowsException.exception(AccountErrorCode.NOT_AVAIL_ROLE);
        }
    }
}
