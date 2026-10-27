package com.newzkl.platform.base.biz.store.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrFormatter;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreAccountRepository;
import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreAccountDAO;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreAccountDO;
import com.newzkl.platform.base.biz.store.model.dto.StoreAccount;
import com.newzkl.platform.base.biz.store.model.query.StoreAccountQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreAccountRes;
import com.newzkl.platform.base.common.core.model.enums.CacheKey;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class StoreAccountRepositoryImpl extends RepositorySupport implements StoreAccountRepository {

    private final StoreAccountDAO storeAccountDAO;

    @Override
    public Page<StoreAccountRes> queryStoreAccountPage(StoreAccountQuery query) {
        return TransferUtils.transferPage(
                storeAccountDAO.selectPage(RepositorySupport.page(query), storeAccountDAO.getLw(query)),
                StoreAccountRes::new);
    }

    @Override
    public StoreAccount storeAccount(StoreAccountQuery query) {
        StoreAccountDO storeAccountDO = getOne(storeAccountDAO, storeAccountDAO.getLw(query));
        return storeAccountDO == null ? null : TransferUtils.transfer(storeAccountDO, StoreAccount::new);
    }

    @Override
    public boolean exists(StoreAccountQuery query) {
        return storeAccountDAO.exists(storeAccountDAO.getLw(query));
    }

    @Override
    public void createStoreAccount(StoreAccount storeAccount) {
        storeAccountDAO.insert(TransferUtils.transfer(storeAccount, StoreAccountDO::new));
    }

    @Override
    public void updateStoreAccount(StoreAccount storeAccount) {
        storeAccountDAO.updateById(TransferUtils.transfer(storeAccount, StoreAccountDO::new));
    }

    @Override
    public void refreshStoreAccountCache(Long accountId) {
        StoreAccountQuery query = new StoreAccountQuery();
        query.setAccountId(accountId);
        query.addSortField("relation_type");
        List<Long> storeIdList = storeAccountDAO.selectList(storeAccountDAO.getLw(query))
                .stream()
                .map(StoreAccountDO::getStoreId)
                .collect(Collectors.toList());

        String cacheKey = StrFormatter.format(CacheKey.STORE_ACCOUNT_RELATION, accountId);
        RedisUtil.del(cacheKey);
        if (CollUtil.isNotEmpty(storeIdList)) {
            RedisUtil.lRPush(cacheKey, storeIdList.toArray());
        }
    }

    @Override
    public Long getDefaultStoreId(Long accountId) {
        StoreAccountQuery query = new StoreAccountQuery();
        query.setAccountId(accountId);
        query.setIsDefault(CommonEnum.YesOrNo.YES);
        StoreAccount storeAccount = storeAccount(query);
        return storeAccount == null ? null : storeAccount.getStoreId();
    }

    @Override
    public Map<Long, Integer> storeAccountCount(List<Long> storeIdList) {
        if (CollUtil.isEmpty(storeIdList)) {
            return Collections.emptyMap();
        }
        StoreAccountQuery query = new StoreAccountQuery();
        query.setStoreIdList(storeIdList);
        List<StoreAccountDO> list = storeAccountDAO.selectList(storeAccountDAO.getLw(query));
        if (CollUtil.isEmpty(list)) {
            return Collections.emptyMap();
        }

        return list.stream()
                .filter(account -> account.getStoreId() != null)
                .collect(Collectors.groupingBy(
                        StoreAccountDO::getStoreId,
                        Collectors.collectingAndThen(
                                Collectors.counting(),
                                Long::intValue
                        )
                ));
    }
}
