package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.req.StoreAccountPayMsg;
import com.newzkl.platform.base.biz.store.model.dto.StoreAccount;
import com.newzkl.platform.base.biz.store.model.req.StoreAccountCreateReq;
import com.newzkl.platform.base.biz.store.model.query.StoreAccountQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreAccountUpdateReq;
import com.newzkl.platform.base.biz.store.model.res.StoreAccountRes;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreAccountRepository;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreAccountDomain;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 门店用户关系
 */
@Service
@lombok.RequiredArgsConstructor
public class StoreAccountDomainImpl implements StoreAccountDomain {

    private final StoreAccountRepository storeAccountRepository;

    @Override
    public void createStoreAccount(StoreAccountCreateReq req) {
        storeAccountRepository.createStoreAccount(TransferUtils.transfer(req, StoreAccount::new));
    }

    @Override
    public void updateStoreAccount(StoreAccountUpdateReq req) {
        storeAccountRepository.updateStoreAccount(TransferUtils.transfer(req, StoreAccount::new));
    }

    @Override
    public Page<StoreAccountRes> queryStoreAccountPage(StoreAccountQuery req) {
        if (CollUtil.isEmpty(req.getSortField())) {
            req.addDescSortField("id");
        }
        return storeAccountRepository.queryStoreAccountPage(req);
    }

    @Override
    public void storeAccountPayEvent(StoreAccountPayMsg storeAccountPayMsg) {
        storeAccountRepository.storeAccountPayEvent(storeAccountPayMsg);
    }

    @Override
    public Long getDefaultStoreId(Long accountId) {
        return storeAccountRepository.getDefaultStoreId(accountId);
    }

    @Override
    public Map<Long, Integer> storeAccountCount(List<Long> storeIdList) {
        return storeAccountRepository.storeAccountCount(storeIdList);
    }
}
