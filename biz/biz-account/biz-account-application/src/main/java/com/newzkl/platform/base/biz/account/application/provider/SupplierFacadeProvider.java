package com.newzkl.platform.base.biz.account.application.provider;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicy;
import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicySupport;
import com.newzkl.platform.base.biz.account.facade.SupplierFacade;
import com.newzkl.platform.base.biz.account.facade.model.SupplierIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.SupplierRpcQuery;
import com.newzkl.platform.base.biz.account.model.vo.SupplierVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigOutVO;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 供应商 Facade 实现
 *
 * <p>按供应商身份从 {@link AbsIdentityPolicySupport} 获取唯一策略，
 * 供 account 侧聚合与审核插件读取供应商数据。</p>
 *
 * @author muc_fang
 */
@Service
public class SupplierFacadeProvider implements SupplierFacade {

    @Override
    public SupplierOutVO getSupplierVO(SupplierIdRpcQuery query) {
        Long accountId = query == null ? null : query.getAccountId();
        return toOutVO(supplierPolicy().getById(accountId));
    }

    @Override
    public List<SettlementConfigOutVO> settlementConfigList(SupplierRpcQuery query) {
        return supplierPolicy().listSettlementConfigs(query == null ? null : query.getIdList());
    }

    @Override
    public Page<SupplierOutVO> supplierPage(SupplierRpcQuery query) {
        return TransferUtils.transferPage(supplierPolicy().page(query), this::toOutVO);
    }

    /**
     * 将供应商身份信息转换为对外视图
     *
     * @param supplier 供应商身份信息
     * @return 对外视图
     */
    private SupplierOutVO toOutVO(SupplierVO supplier) {
        return TransferUtils.transfer(supplier, SupplierOutVO.class);
    }

    /**
     * 获取供应商身份策略
     *
     * @return 供应商身份策略
     */
    private AbsIdentityPolicy supplierPolicy() {
        return AbsIdentityPolicySupport.getPolicy(AccountEnum.Identity.SUPPLIER);
    }
}
