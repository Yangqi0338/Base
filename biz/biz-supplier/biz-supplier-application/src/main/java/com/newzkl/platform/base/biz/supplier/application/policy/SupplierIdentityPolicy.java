package com.newzkl.platform.base.biz.supplier.application.policy;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicy;
import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.SupplierRpcQuery;
import com.newzkl.platform.base.biz.account.model.auth.req.IdentityCustomSaveReq;
import com.newzkl.platform.base.biz.account.model.req.AccountReq;
import com.newzkl.platform.base.biz.account.model.req.IdentityRegisterRes;
import com.newzkl.platform.base.biz.account.model.req.SupplierQuery;
import com.newzkl.platform.base.biz.account.model.res.SupplierAuditRes;
import com.newzkl.platform.base.biz.account.model.vo.SupplierVO;
import com.newzkl.platform.base.biz.supplier.domain.SupplierDomain;
import com.newzkl.platform.base.biz.supplier.model.dto.SupplierDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import com.newzkl.platform.base.common.ddd.facade.CompanyInfoVO;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigOutVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 供应商身份策略
 *
 * <p>负责供应商注册、注销及审核业务。</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class SupplierIdentityPolicy extends AbsIdentityPolicy {

    private final SupplierDomain supplierDomain;

    @RpcReference
    private AccountFacade accountFacade;

    @Override
    public AccountEnum.Identity support() {
        return AccountEnum.Identity.SUPPLIER;
    }

    @Override
    public IdentityRegisterRes register(IdentityCustomSaveReq req) {
        Long id = req.getId();
        supplierDomain.register(id);
        return new IdentityRegisterRes(null, id);
    }

    @Override
    public void delete(Long id) {
        supplierDomain.delete(id);
    }

    @Override
    public void saveByAccount(AccountReq req) {
    }

    @Override
    public SupplierVO getById(Long id) {
        return id == null ? null : toSupplierVO(supplierDomain.supplierBase(id));
    }

    @Override
    public List<SupplierVO> listByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        return supplierDomain.listByIds(ids).stream().map(this::toSupplierVO).toList();
    }

    @Override
    public List<Long> listIds() {
        return supplierDomain.listIds();
    }

    @Override
    public void submitAudit(Long id, CompanyInfoVO companyInfo) {
        supplierDomain.supplierSubmitAudit(id, companyInfo);
    }

    @Override
    public void auditPass(Long id) {
        supplierDomain.supplierAuditPass(id);
    }

    @Override
    public void auditFail(Long id, String reason) {
        supplierDomain.auditFail(id, reason);
    }

    @Override
    public Page<SupplierAuditRes> auditPage(SupplierQuery query) {
        com.newzkl.platform.base.biz.supplier.model.query.SupplierQuery supplierQuery =
                TransferUtils.transfer(query, com.newzkl.platform.base.biz.supplier.model.query.SupplierQuery.class);
        Page<SupplierDTO> source = supplierDomain.supplierAuditPage(supplierQuery);
        Page<SupplierAuditRes> target = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        Map<Long, AccountRpcVO> accountMap = accountInfoMap(source.getRecords().stream()
                .map(SupplierDTO::getId)
                .toList());
        target.setRecords(source.getRecords().stream()
                .map(item -> toAuditRes(item, accountMap.get(item.getId())))
                .toList());
        return target;
    }

    @Override
    public SupplierAuditRes auditDetail(Long id) {
        return toAuditRes(supplierDomain.supplierAuditDetail(id));
    }

    @Override
    public void promisePaySubmitAudit(Long id) {
        supplierDomain.promisePaySubmitAudit(id);
    }

    @Override
    public void promisePayAuditSuccess(Long id, Money amount) {
        supplierDomain.promisePayAuditSuccess(id, amount);
    }

    @Override
    public void promisePayAuditFail(Long id) {
        supplierDomain.promisePayAuditFail(id);
    }

    @Override
    public List<SettlementConfigOutVO> listSettlementConfigs(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, SupplierDTO> supplierMap = supplierDomain.listByIds(ids).stream()
                .collect(Collectors.toMap(SupplierDTO::getId, item -> item, (left, right) -> left));
        return ids.stream()
                .map(id -> {
                    SettlementConfigOutVO out = new SettlementConfigOutVO();
                    out.setId(id);
                    SupplierDTO supplier = supplierMap.get(id);
                    out.setConfig(supplier == null ? null : supplier.getPeriodSetConfig());
                    return out;
                })
                .toList();
    }

    @Override
    public Page<SupplierVO> page(SupplierRpcQuery query) {
        SupplierRpcQuery pageQuery = query == null ? new SupplierRpcQuery() : query;
        Page<SupplierDTO> source = supplierDomain.page(pageQuery.getPageNo(), pageQuery.getPageSize());
        return TransferUtils.transferPage(source, this::toSupplierVO);
    }

    /**
     * 供应商 DTO 转 account 的 SupplierVO
     *
     * @param supplier 供应商 DTO
     * @return SupplierVO
     */
    private SupplierVO toSupplierVO(SupplierDTO supplier) {
        if (supplier == null) {
            return null;
        }
        SupplierVO vo = TransferUtils.transfer(supplier, SupplierVO.class);
        if (supplier.getExt() != null) {
            vo.setApplyTime(supplier.getExt().getApplyTime());
        }
        return vo;
    }

    /**
     * 批量查询账号展示信息
     *
     * @param accountIds 账号 ID 列表
     * @return 账号 ID 到账号信息的映射
     */
    private Map<Long, AccountRpcVO> accountInfoMap(List<Long> accountIds) {
        if (accountIds == null || accountIds.isEmpty()) {
            return Collections.emptyMap();
        }
        AccountRpcQuery accountRpcQuery = new AccountRpcQuery();
        accountRpcQuery.setClient(AccountEnum.Client.SUPPLIER);
        accountRpcQuery.setIdList(accountIds.stream().distinct().toList());
        return accountFacade.accountInfoList(accountRpcQuery)
                .stream()
                .collect(Collectors.toMap(AccountRpcVO::getId, item -> item, (left, right) -> left));
    }

    /**
     * 供应商 DTO 转审核出参
     *
     * @param supplier 供应商 DTO
     * @return 审核出参
     */
    private SupplierAuditRes toAuditRes(SupplierDTO supplier) {
        if (supplier == null) {
            return null;
        }
        return toAuditRes(supplier, accountInfoMap(List.of(supplier.getId())).get(supplier.getId()));
    }

    /**
     * 供应商 DTO 转审核出参
     *
     * @param supplier 供应商 DTO
     * @param account  账号信息
     * @return 审核出参
     */
    private SupplierAuditRes toAuditRes(SupplierDTO supplier, AccountRpcVO account) {
        if (supplier == null) {
            return null;
        }
        SupplierAuditRes res = TransferUtils.transfer(supplier, SupplierAuditRes.class);
        if (supplier.getExt() != null) {
            res.setApplyTime(supplier.getExt().getApplyTime());
        }
        if (account != null) {
            res.setUsername(account.getUsername());
            res.setRealName(account.getRealName());
        }
        return res;
    }
}
