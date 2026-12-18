package com.newzkl.platform.base.biz.supplier.domain.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.facade.CompanyInfoVO;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.biz.supplier.domain.SupplierDomain;
import com.newzkl.platform.base.biz.supplier.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.supplier.domain.adapt.repository.IndustryRepository;
import com.newzkl.platform.base.biz.supplier.domain.adapt.repository.SupplierRepository;
import com.newzkl.platform.base.biz.supplier.model.vo.IndustryVO;
import com.newzkl.platform.base.biz.supplier.model.dto.SupplierDTO;
import com.newzkl.platform.base.biz.supplier.model.query.SupplierQuery;
import com.newzkl.platform.base.biz.supplier.model.req.SupplierReq;
import com.newzkl.platform.base.biz.supplier.model.res.SupplierRes;
import com.newzkl.platform.base.biz.supplier.model.vo.SupplierExt;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.SupplierErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 供应商领域服务实现
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class SupplierDomainImpl implements SupplierDomain {

    /**
     * 供应商可经营的最大行业数
     */
    private static final int MAX_INDUSTRY_NUM = 5;

    private final SupplierRepository supplierRepository;
    private final AccountApi supplierAccountApi;
    private final IndustryRepository industryRepository;

    @Override
    public void register(Long accountId) {
        ThrowsException.isNull(accountId, AccountErrorCode.PARAM_ERROR, "供应商账号不能为空");
        SupplierDTO supplier = new SupplierDTO();
        supplier.setId(accountId);
        supplier.setState(SupplierEnum.State.INIT);
        supplier.setAuditState(AuditEnum.State.CUSTOM);
        supplier.setPromisePayState(CommonEnum.YesOrNo.NO);
        supplier.setPromisePayAuditState(AuditEnum.State.CUSTOM);
        supplier.setPeriodSetState(CommonEnum.YesOrNo.NO);
        supplier.setShouldPromisePayAmount(Money.of("5000"));
        supplier.setPromisePayConfig(SupplierEnum.PromisePayConfig.IMMEDIATE);
        supplierRepository.save(supplier);
    }

    @Override
    public void delete(Long accountId) {
        supplierRepository.delete(accountId);
    }

    @Override
    public List<Long> listIds() {
        return supplierRepository.listIds();
    }

    @Override
    public List<SupplierDTO> listByIds(List<Long> idList) {
        List<SupplierDTO> suppliers = supplierRepository.listByIds(idList);
        fillIndustryNames(suppliers);
        return suppliers;
    }

    @Override
    public SupplierDTO getById(Long id) {
        return supplierBase(id);
    }

    @Override
    public Page<SupplierDTO> page(int pageNum, int pageSize) {
        SupplierQuery query = new SupplierQuery();
        query.setPageNo(pageNum);
        query.setPageSize(pageSize);
        return supplierAuditPage(query);
    }

    @Override
    public SupplierDTO supplierBase(Long supplierId) {
        SupplierDTO supplier = supplierRepository.getById(supplierId);
        if (supplier != null) {
            fillIndustryNames(List.of(supplier));
        }
        return supplier;
    }

    @Override
    public void supplierEdit(SupplierReq supplierReq) {
        ThrowsException.isNull(supplierReq, BaseErrorCode.PARAM, "供应商修改参数不能为空");
        ThrowsException.isNull(supplierReq.getId(), BaseErrorCode.PARAM, "供应商账号 ID 不能为空");
        if (StrUtil.isNotBlank(supplierReq.getUsername())) {
            AccountRpcVO account = new AccountRpcVO();
            account.setId(supplierReq.getId());
            account.setClient(AccountEnum.Client.SUPPLIER);
            account.setUsername(supplierReq.getUsername());
            supplierAccountApi.editAccount(account);
        }
        SupplierDTO update = new SupplierDTO();
        update.setId(supplierReq.getId());
        update.setAuditState(supplierReq.getAuditState());
        supplierRepository.edit(update);
    }

    @Override
    public SupplierRes supplierDetail(Long supplierId) {
        SupplierDTO supplier = supplierBase(supplierId);
        if (supplier == null) {
            return null;
        }
        SupplierRes res = TransferUtils.transfer(supplier, SupplierRes.class);
        List<AccountRpcVO> accounts = supplierAccountApi.accountInfoByIds(List.of(supplierId));
        AccountRpcVO account = accounts == null || accounts.isEmpty() ? null : accounts.getFirst();
        if (account != null) {
            res.setUsername(account.getUsername());
            res.setRealName(account.getRealName());
            res.setNickname(account.getNickname());
            res.setHead(account.getHead());
            res.setPhone(account.getPhone());
            res.setYqm(account.getYqm());
            res.setAccountState(account.getState());
            res.setLastLoginTime(account.getLastLoginTime());
            res.setInviteAccountId(account.getInviteAccountId());
        }
        return res;
    }

    @Override
    public void supplierSubmitAudit(Long accountId, CompanyInfoVO companyInfo) {
        ThrowsException.isNull(accountId, BaseErrorCode.PARAM, "账号ID不能为空");
        ThrowsException.isNull(companyInfo, BaseErrorCode.PARAM, "companyInfo不能为空");
        SupplierDTO current = requireSupplier(accountId);
        ThrowsException.isTrue(current.getState() != SupplierEnum.State.INIT, SupplierErrorCode.AUDIT_STATE);
        SupplierDTO update = new SupplierDTO();
        update.setId(accountId);
        update.setCompanyInfo(companyInfo);
        update.setCompanyAreaCode(companyInfo.getCompanyAreaCode());
        update.setState(SupplierEnum.State.AUDITING);
        update.setAuditState(AuditEnum.State.AUDITING);
        SupplierExt ext = new SupplierExt();
        ext.setApplyTime(LocalDateTime.now());
        update.setExt(ext);
        ThrowsException.isTrue(supplierRepository.editCas(update, SupplierEnum.State.INIT, true) == 0,
                SupplierErrorCode.AUDIT_STATE);
    }

    @Override
    public void supplierAuditPass(Long accountId) {
        SupplierDTO current = requireSupplier(accountId);
        ThrowsException.isTrue(current.getState() != SupplierEnum.State.AUDITING, SupplierErrorCode.AUDIT_STATE);
        CompanyInfoVO companyInfo = current.getCompanyInfo();
        ThrowsException.isNull(companyInfo, BaseErrorCode.PARAM, "companyInfo不能为空");
        SupplierDTO update = new SupplierDTO();
        update.setId(accountId);
        update.setName(companyInfo.getCompanyName());
        update.setIndustryIdList(companyInfo.getManageIndustryIdList());
        update.setState(SupplierEnum.State.NORMAL);
        update.setAuditState(AuditEnum.State.SUCCESS);
        update.setCompanyInfo(companyInfo);
        update.setCompanyAreaCode(companyInfo.getCompanyAreaCode());
        update.setPromisePayState(CommonEnum.YesOrNo.NO);
        update.setInTime(LocalDateTime.now());
        ThrowsException.isTrue(supplierRepository.editCas(update, SupplierEnum.State.AUDITING, true) == 0,
                SupplierErrorCode.AUDIT_STATE);
    }

    @Override
    public void auditFail(Long accountId, String reason) {
        SupplierDTO current = requireSupplier(accountId);
        ThrowsException.isTrue(current.getState() != SupplierEnum.State.AUDITING, SupplierErrorCode.AUDIT_STATE);
        SupplierDTO update = new SupplierDTO();
        update.setId(accountId);
        update.setState(SupplierEnum.State.INIT);
        update.setAuditState(AuditEnum.State.FAIL);
        update.setAuditRefuseReason(reason);
        ThrowsException.isTrue(supplierRepository.editCas(update, SupplierEnum.State.AUDITING, false) == 0,
                SupplierErrorCode.AUDIT_STATE);
    }

    @Override
    public Page<SupplierDTO> supplierAuditPage(SupplierQuery query) {
        Page<SupplierDTO> page = supplierRepository.page(query);
        fillIndustryNames(page.getRecords());
        return page;
    }

    @Override
    public SupplierDTO supplierAuditDetail(Long supplierId) {
        return supplierBase(supplierId);
    }

    @Override
    public void promisePaySubmitAudit(Long accountId) {
        SupplierDTO update = new SupplierDTO();
        update.setId(accountId);
        update.setPromisePayAuditState(AuditEnum.State.AUDITING);
        supplierRepository.edit(update);
    }

    @Override
    public void promisePayAuditSuccess(Long accountId, Money amount) {
        SupplierDTO current = requireSupplier(accountId);
        if (current.getPromisePayState() == CommonEnum.YesOrNo.YES) {
            return;
        }
        SupplierDTO update = new SupplierDTO();
        update.setId(accountId);
        update.setState(SupplierEnum.State.NORMAL);
        update.setPromisePayState(CommonEnum.YesOrNo.YES);
        update.setPromisePayAuditState(AuditEnum.State.SUCCESS);
        update.setPromisePayAmount(amount);
        supplierRepository.edit(update);
    }

    @Override
    public void promisePayAuditFail(Long accountId) {
        SupplierDTO update = new SupplierDTO();
        update.setId(accountId);
        update.setPromisePayAuditState(AuditEnum.State.FAIL);
        supplierRepository.edit(update);
    }

    @Override
    public void edit(SupplierDTO supplier) {
        ThrowsException.isNull(supplier, BaseErrorCode.PARAM, "供应商数据不能为空");
        ThrowsException.isNull(supplier.getId(), BaseErrorCode.PARAM, "供应商账号 ID 不能为空");
        supplierRepository.edit(supplier);
    }

    @Override
    public void periodSet(Long id, SettlementConfigVO periodSetConfig) {
        SupplierDTO update = new SupplierDTO();
        update.setId(id);
        update.setPeriodSetState(CommonEnum.YesOrNo.YES);
        update.setPeriodSetConfig(periodSetConfig);
        supplierRepository.edit(update);
        tripInState(id);
    }

    @Override
    public void shouldPromisePayAmountSet(Long id, Money shouldPromisePayAmount,
                                         SupplierEnum.PromisePayConfig promisePayConfig) {
        SupplierDTO update = new SupplierDTO();
        update.setId(id);
        update.setShouldPromisePayAmount(shouldPromisePayAmount);
        update.setPromisePayConfig(promisePayConfig);
        supplierRepository.edit(update);
        tripInState(id);
    }

    @Override
    public void addIndustry(Long id, List<Long> industryIdList) {
        SupplierDTO current = requireSupplier(id);
        List<Long> merged = new ArrayList<>(toLongList(current.getIndustryIdList()));
        if (CollUtil.isNotEmpty(industryIdList)) {
            merged.addAll(industryIdList);
        }
        List<Long> distinct = merged.stream().filter(java.util.Objects::nonNull)
                .distinct().collect(Collectors.toList());
        ThrowsException.isTrue(AccountEnum.Identity.SUPPLIER == SecurityUtils.getIdentity()
                && distinct.size() > MAX_INDUSTRY_NUM, SupplierErrorCode.OVER_INDUSTRY);
        SupplierDTO update = new SupplierDTO();
        update.setId(id);
        update.setIndustryIdList(CollUtil.join(distinct, ","));
        supplierRepository.edit(update);
    }

    /**
     * 触发入驻判定
     *
     * @param id 供应商账号 ID
     */
    private void tripInState(Long id) {
        SupplierDTO current = supplierRepository.getById(id);
        if (current == null || current.getPeriodSetState() != CommonEnum.YesOrNo.YES) {
            return;
        }
        boolean promisePaid = current.getPromisePayState() == CommonEnum.YesOrNo.YES;
        boolean delayConfig = SupplierEnum.PromisePayConfig.DELAY == current.getPromisePayConfig();
        if (!promisePaid && !delayConfig) {
            return;
        }
        SupplierDTO update = new SupplierDTO();
        update.setId(id);
        update.setState(SupplierEnum.State.NORMAL);
        supplierRepository.edit(update);
    }

    /** 每批供应商只查询一次行业，按各自的绑定顺序展示仍然存在的行业。 */
    private void fillIndustryNames(List<SupplierDTO> suppliers) {
        List<Long> ids = suppliers.stream().flatMap(item -> toLongList(item.getIndustryIdList()).stream())
                .distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, String> names = industryRepository.listByIds(ids).stream()
                .filter(item -> StrUtil.isNotBlank(item.getName()))
                .collect(Collectors.toMap(IndustryVO::getId, IndustryVO::getName));
        for (SupplierDTO supplier : suppliers) {
            String name = toLongList(supplier.getIndustryIdList()).stream().distinct()
                    .map(names::get).filter(StrUtil::isNotBlank).collect(Collectors.joining(","));
            supplier.setIndustryName(StrUtil.emptyToNull(name));
        }
    }

    /**
     * 逗号分隔的 ID 串转 ID 列表
     *
     * @param source 逗号分隔的 ID 串
     * @return ID 列表
     */
    private List<Long> toLongList(String source) {
        if (StrUtil.isEmpty(source) || source.contains("null")) {
            return new ArrayList<>();
        }
        return StrUtil.split(source, ',').stream()
                .map(String::trim)
                .filter(StrUtil::isNotEmpty)
                .map(Long::parseLong)
                .collect(Collectors.toList());
    }

    /**
     * 按 ID 取供应商，不存在直接抛
     *
     * @param supplierId 供应商账号 ID
     * @return 供应商 DTO
     */
    private SupplierDTO requireSupplier(Long supplierId) {
        SupplierDTO supplier = supplierRepository.getById(supplierId);
        ThrowsException.isNull(supplier, BaseErrorCode.NODATA, "供应商记录不存在");
        return supplier;
    }
}
