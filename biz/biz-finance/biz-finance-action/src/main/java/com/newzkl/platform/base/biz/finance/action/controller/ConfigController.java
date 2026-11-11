package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.model.account.req.BatchQueryConfigChannelQuery;
import com.newzkl.platform.base.biz.finance.model.account.req.ServiceFeeConfigEdit;
import com.newzkl.platform.base.biz.finance.model.account.res.BatchQueryConfigChannelRes;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.finance.model.account.vo.ServiceFeeConfigVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.ComputingConfigVO;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 配置类控制器
 *
 * @author KC
 */
@RestController
@RequestMapping("/config")
@RequiredArgsConstructor
@FuncPermission("配置类")
public class ConfigController {

    private final AccountPurseConfigDomain accountPurseConfigDomain;

    /**
     * 批量查询渠道商服务费配置
     *
     * @param req 批量查询请求
     * @return 渠道商配置列表
     */
    @PostMapping("/batchQueryChannelConfig")
    @ApiPending
    public PlatformResult<List<BatchQueryConfigChannelRes>> batchQueryChannelConfig(@RequestBody BatchQueryConfigChannelQuery req) {
        if (req.getAccountId() != null && req.getAccountId().size() > 0) {
            return PlatformResult.success(accountPurseConfigDomain.batchQueryChannelConfig(req));
        }
        return PlatformResult.success();
    }

    /**
     * 渠道商服务费修改
     *
     * <p>选品范围兼容两处契约位: 优先取 {@code serviceFeeConfigVO.palletScope}(前端实际下传位置),
     * 缺省时回退到入参顶层 {@code palletScope}; 两者皆空则由领域层按"不改动"处理。</p>
     *
     * @param serviceFeeConfigEdit 服务费修改入参
     * @return 空结果
     */
    @PostMapping("/serviceFeeConfigEdit")
    @FuncPermission("渠道商服务费修改")
    public PlatformResult<Void> serviceFeeConfigEdit(@RequestBody @Valid ServiceFeeConfigEdit serviceFeeConfigEdit) {
        ServiceFeeConfigVO serviceFeeConfigVO = serviceFeeConfigEdit.getServiceFeeConfigVO();
        if (serviceFeeConfigVO.getPalletScope() == null) {
            serviceFeeConfigVO.setPalletScope(serviceFeeConfigEdit.getPalletScope());
        }
        accountPurseConfigDomain.serviceFeeConfigEdit(serviceFeeConfigEdit.getAccountId(), serviceFeeConfigVO);
        return PlatformResult.success();
    }

    /**
     * 查询渠道商服务费
     * @param idCommand 渠道商ID入参
     * @return 服务费配置
     */
    @PostMapping("/queryServiceFeeConfig")
    public PlatformResult<ServiceFeeConfigVO> queryServiceFeeConfig(@RequestBody @Valid IdCommand idCommand) {
        return PlatformResult.success(accountPurseConfigDomain.queryServiceFeeConfig(idCommand.getId()));
    }

    /**
     * 查询供应商配置
     *
     * @return 供应商配置
     */
    @PostMapping("/querySupplierConfig")
    public PlatformResult<ConfigSupplierVO> querySupplierConfig() {
        return PlatformResult.success(accountPurseConfigDomain.querySupplierConfig());
    }

    /**
     * 保存供应商配置
     *
     * @param configSupplierVO 供应商配置
     * @return 成功结果
     */
    @FuncPermission("保存供应商配置")
    @PostMapping("/saveSupplierConfig")
    public PlatformResult<Boolean> saveSupplierConfig(@RequestBody ConfigSupplierVO configSupplierVO) {
        accountPurseConfigDomain.saveSupplierConfig(configSupplierVO);
        return PlatformResult.success();
    }

    /**
     * 查询算力账户兑换比例
     *
     * <p>未配置时 {@code ratio} 为 null; 供应商端只读</p>
     *
     * @return 算力账户配置
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.SUPPLIER})
    @FuncPermission("算力账户兑换比例查询")
    @PostMapping("/queryComputingConfig")
    public PlatformResult<ComputingConfigVO> queryComputingConfig() {
        return PlatformResult.success(accountPurseConfigDomain.queryComputingConfig());
    }

    /**
     * 保存算力账户兑换比例
     *
     * <p>比例含义为 1 分 = N 算力, N 为正整数</p>
     *
     * @param config 算力账户配置
     * @return 空结果
     */
    @RoleLimit(client = AccountEnum.Client.ADMIN)
    @FuncPermission("算力账户兑换比例保存")
    @PostMapping("/saveComputingConfig")
    public PlatformResult<Void> saveComputingConfig(@RequestBody ComputingConfigVO config) {
        accountPurseConfigDomain.saveComputingConfig(config);
        return PlatformResult.success();
    }
}
