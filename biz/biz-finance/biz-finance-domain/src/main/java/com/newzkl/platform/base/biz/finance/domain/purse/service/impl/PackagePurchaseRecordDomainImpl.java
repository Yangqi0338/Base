package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.PackagePurchaseRecordRepository;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PackagePurchaseRecordVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 套餐购买记录领域服务实现
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PackagePurchaseRecordDomainImpl implements PackagePurchaseRecordDomain {

    private final PackagePurchaseRecordRepository packagePurchaseRecordRepository;

    @Override
    public void reserve(PackagePurchaseRecordReq req) {
        packagePurchaseRecordRepository.save(req, PaymentEnum.PayState.PENDING);
    }

    @Override
    public void recordSuccess(PackagePurchaseRecordReq req) {
        packagePurchaseRecordRepository.save(req, PaymentEnum.PayState.SUCCESS);
    }

    @Override
    public void confirmSuccess(String purchaseNo) {
        int rows = packagePurchaseRecordRepository.confirm(purchaseNo);
        if (rows == 0) {
            log.warn("套餐购买记录确认未命中, purchaseNo={}", purchaseNo);
        }
    }

    @Override
    public void close(String purchaseNo) {
        packagePurchaseRecordRepository.close(purchaseNo);
    }

    @Override
    public long countPurchased(Long accountId, PurseEnum.User accountType, List<Long> packageIds) {
        return packagePurchaseRecordRepository.countPurchased(accountId, accountType, packageIds);
    }

    @Override
    public Page<PackagePurchaseRecordVO> queryPage(PackagePurchaseRecordQuery query) {
        return packagePurchaseRecordRepository.queryPage(query);
    }
}
