package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.model.account.req.BatchQueryConfigChannelQuery;
import com.newzkl.platform.base.biz.finance.model.account.req.ServiceFeeConfigEdit;
import com.newzkl.platform.base.biz.finance.model.account.res.BatchQueryConfigChannelRes;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.finance.model.account.vo.ServiceFeeConfigVO;
import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomePoolViewDTO;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciIncomePoolRes;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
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
    private final CciIncomeDomain cciIncomeDomain;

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
     * <p>响应含算力兑换比例 {@code ratio}; 未配置时为 null, 不内置默认比例</p>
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
     * <p>供应商字段与算力兑换比例整体覆盖写入同一份配置; 比例必填且为 1~1000000 的正整数</p>
     *
     * @param configSupplierVO 供应商配置
     * @return 成功结果
     */
    @RoleLimit(client = AccountEnum.Client.ADMIN)
    @FuncPermission("保存供应商配置")
    @PostMapping("/saveSupplierConfig")
    public PlatformResult<Boolean> saveSupplierConfig(@RequestBody ConfigSupplierVO configSupplierVO) {
        accountPurseConfigDomain.saveSupplierConfig(configSupplierVO);
        return PlatformResult.success();
    }

    /**
     * 查询 CCI 资金池
     *
     * <p>返回总资金 S、虚拟资金 V 与当前单价; 只读快照不加锁, 单价按 V 大于 0 取 S/V,
     * 否则取配置初始单价 D1（未配置时为空）</p>
     *
     * @return 资金池快照
     */
    @PostMapping("/cciIncomePoolGet")
    public PlatformResult<CciIncomePoolRes> cciIncomePoolGet() {
        CciIncomePoolViewDTO view = cciIncomeDomain.poolSnapshot();
        return PlatformResult.success(TransferUtils.transfer(view, CciIncomePoolRes.class));
    }
}
