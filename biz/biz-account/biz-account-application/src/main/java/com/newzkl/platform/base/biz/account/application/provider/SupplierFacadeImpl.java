package com.newzkl.platform.base.biz.account.application.provider;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.application.service.UserQueryService;
import com.newzkl.platform.base.biz.account.facade.SupplierFacade;
import com.newzkl.platform.base.biz.account.facade.model.SupplierIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.SupplierRpcQuery;
import com.newzkl.platform.base.biz.account.model.assembler.identity.SupplierAssembler;
import com.newzkl.platform.base.biz.account.model.req.SupplierQuery;
import com.newzkl.platform.base.biz.account.model.res.SupplierRes;
import com.newzkl.platform.base.biz.account.model.vo.SupplierVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigOutVO;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @author muc_fang
 * @Description:
 
 */
@RequiredArgsConstructor
@Component
public class SupplierFacadeImpl implements SupplierFacade {

    private final UserQueryService supplierQueryAppService;
    private final SupplierAssembler supplierAssembler;

    @Override
    public SupplierOutVO getSupplierVO(SupplierIdRpcQuery query) {
        Long accountId = query.getAccountId();
        SupplierVO supplierVO = supplierQueryAppService.supplierVO(accountId);
        return supplierAssembler.vo2OutVO(supplierVO);
    }

    @Override
    public List<SettlementConfigOutVO> settlementConfigList(SupplierRpcQuery query) {
        SupplierQuery supplierQuery = TransferUtils.transfer(query, SupplierQuery.class);
        supplierQuery.resetQueryList();
        List<SupplierRes> supplierVOList = supplierQueryAppService.supplierPage(supplierQuery).getRecords();
        return supplierVOList.stream().map(supplierVO -> {
            SettlementConfigOutVO outVO = supplierAssembler.config2OutVO(supplierVO.getPeriodSetConfig());
            // 未设账期的供应商不应让整笔下单 500; 返回空配置由调用方判空
            if (outVO == null) {
                outVO = new SettlementConfigOutVO();
            }
            outVO.setId(supplierVO.getId());
            return outVO;
        }).toList();
    }

    @Override
    public Page<SupplierOutVO> supplierPage(SupplierRpcQuery rpcQuery) {
        SupplierQuery supplierQuery = TransferUtils.transfer(rpcQuery, SupplierQuery.class);
        Page<SupplierRes> page = supplierQueryAppService.supplierPage(supplierQuery);
        return TransferUtils.transferPage(page, SupplierOutVO.class);
    }
}
