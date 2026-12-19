package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountBaseInfo;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountGroupInfo;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreAccountRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreAccountDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreAccount;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreAccountQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreAccountCreateReq;
import com.newzkl.platform.base.biz.store.model.req.StoreAccountPayMsg;
import com.newzkl.platform.base.biz.store.model.req.StoreAccountUpdateReq;
import com.newzkl.platform.base.biz.store.model.res.StoreAccountRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 门店用户关系
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class StoreAccountDomainImpl implements StoreAccountDomain {

    private final StoreAccountRepository storeAccountRepository;

    private final StoreRepository storeRepository;

    private final AccountApi accountApi;

    @Override
    public void createStoreAccount(StoreAccountCreateReq req) {
        createStoreAccount(TransferUtils.transfer(req, StoreAccount::new));
    }

    @Override
    public void bindOnRegistration(StoreAccountCreateReq req) {
        bindStoreAccount(TransferUtils.transfer(req, StoreAccount::new));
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
        if (StrUtil.isNotEmpty(req.getNickname())) {
            List<Long> memberIdList = accountApi.queryMember(req.getNickname());
            if (CollUtil.isEmpty(memberIdList)) {
                return new Page<>(req.getPageNo(), req.getPageSize());
            }
            req.setAccountIdList(memberIdList);
        }

        Page<StoreAccountRes> page = storeAccountRepository.queryStoreAccountPage(req);
        if (CollUtil.isEmpty(page.getRecords())) {
            return page;
        }
        fillAccountInfo(page.getRecords());
        fillStoreName(page.getRecords());
        return page;
    }

    @Override
    public void storeAccountPayEvent(StoreAccountPayMsg storeAccountPayMsg) {
        Long accountId = storeAccountPayMsg.getAccountId();
        if (storeAccountPayMsg.getStoreId() == null || accountId == null) {
            log.warn("门店客户支付事件跳过: 门店或账号为空, storeId: {}, accountId: {}",
                    storeAccountPayMsg.getStoreId(), accountId);
            return;
        }
        LocalDateTime payTime = LocalDateTime.now();

        // 同一门店与账号已绑定则只刷新最后支付信息; 换渠道商(不同门店)新增一条, 默认标记由首次绑定决定
        StoreAccountQuery boundQuery = new StoreAccountQuery();
        boundQuery.setStoreId(storeAccountPayMsg.getStoreId());
        boundQuery.setAccountId(accountId);
        StoreAccount bound = storeAccountRepository.storeAccount(boundQuery);
        if (bound != null) {
            StoreAccount update = new StoreAccount();
            update.setId(bound.getId());
            update.setLastPayTime(payTime);
            update.setLastPayAmount(storeAccountPayMsg.getPayAmount());
            storeAccountRepository.updateStoreAccount(update);
            return;
        }

        StoreAccount storeAccount = new StoreAccount();
        storeAccount.setStoreId(storeAccountPayMsg.getStoreId());
        storeAccount.setAccountId(accountId);
        storeAccount.setLastPayTime(payTime);
        storeAccount.setLastPayAmount(storeAccountPayMsg.getPayAmount());
        createStoreAccount(storeAccount);
    }

    @Override
    public Long getDefaultStoreId(Long accountId) {
        return storeAccountRepository.getDefaultStoreId(accountId);
    }

    @Override
    public Map<Long, Integer> storeAccountCount(List<Long> storeIdList) {
        return storeAccountRepository.storeAccountCount(storeIdList);
    }

    @Override
    public Map<Long, StoreAccountRes> batchQueryStoreByAccountIds(List<Long> accountIdList) {
        if (CollUtil.isEmpty(accountIdList)) {
            return Map.of();
        }
        List<StoreAccount> storeAccountList = storeAccountRepository.listDefaultByAccountIds(accountIdList);
        if (CollUtil.isEmpty(storeAccountList)) {
            return Map.of();
        }
        List<StoreAccountRes> resList = TransferUtils.transfers(storeAccountList, StoreAccountRes::new);
        fillStoreName(resList);
        return resList.stream()
                .filter(res -> res.getAccountId() != null && res.getStoreId() != null)
                .collect(Collectors.toMap(StoreAccountRes::getAccountId, Function.identity(),
                        (first, second) -> first));
    }

    /**
     * 旧创建入口和支付补绑允许失败，注册绑定直接调用严格逻辑。
     *
     * @param storeAccount 门店客户关系
     */
    private void createStoreAccount(StoreAccount storeAccount) {
        try {
            bindStoreAccount(storeAccount);
        } catch (Exception e) {
            log.error("用户关联门店失败", e);
        }
    }

    private void bindStoreAccount(StoreAccount storeAccount) {
        if (storeAccount.getStoreId() == null || storeAccount.getAccountId() == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "门店或账号不能为空");
        }
        StoreDTO store = store(storeAccount.getStoreId());
        if (store == null) {
            throw new BusinessException(BaseErrorCode.NODATA, "门店");
        }

        // 查询是否已经有关系
        StoreAccountQuery existsQuery = new StoreAccountQuery();
        existsQuery.setStoreId(storeAccount.getStoreId());
        existsQuery.setAccountId(storeAccount.getAccountId());
        if (storeAccountRepository.exists(existsQuery)) {
            return;
        }

        storeAccount.setChannelId(store.getChannelId());
        if (storeAccount.getIsDefault() == null) {
            // 首次绑定(该账号尚无任何门店)落默认, 之后新增的门店关系均为非默认
            StoreAccountQuery boundQuery = new StoreAccountQuery();
            boundQuery.setAccountId(storeAccount.getAccountId());
            storeAccount.setIsDefault(storeAccountRepository.exists(boundQuery)
                    ? CommonEnum.YesOrNo.NO : CommonEnum.YesOrNo.YES);
        }
        storeAccountRepository.createStoreAccount(storeAccount);

        // 更新用户关联门店缓存，默认类型放第一个
        storeAccountRepository.refreshStoreAccountCache(storeAccount.getAccountId());
    }

    /**
     * 查询门店
     *
     * @param storeId 门店ID
     * @return 门店, 无则 null
     */
    private StoreDTO store(Long storeId) {
        StoreQuery query = new StoreQuery();
        query.setId(storeId);
        return storeRepository.store(query);
    }

    /**
     * 填充会员昵称/手机号/头像
     *
     * @param records 门店客户列表
     */
    private void fillAccountInfo(List<StoreAccountRes> records) {
        List<Long> accountIdList = records.stream()
                .map(StoreAccountRes::getAccountId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(accountIdList)) {
            return;
        }
        Map<Long, AccountGroupInfo> accountMap = accountApi.queryMemberByAccountIdList(accountIdList).stream()
                .filter(x -> x.getId() != null)
                .collect(Collectors.toMap(AccountGroupInfo::getId, v -> v));
        for (StoreAccountRes record : records) {
            AccountGroupInfo account = accountMap.get(record.getAccountId());
            if (account != null) {
                record.setNickname(account.getNickname());
                record.setUsername(account.getPhone());
                record.setHeadImg(account.getHead());
            }
        }
    }

    /**
     * 填充门店名称
     *
     * @param records 门店客户列表
     */
    private void fillStoreName(List<StoreAccountRes> records) {
        List<Long> storeIdList = records.stream()
                .map(StoreAccountRes::getStoreId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(storeIdList)) {
            return;
        }
        StoreQuery storeQuery = new StoreQuery();
        storeQuery.setIdList(storeIdList);
        Map<Long, String> storeMap = storeRepository.storeList(storeQuery).stream()
                .collect(Collectors.toMap(StoreDTO::getId, StoreDTO::getName));
        records.forEach(record -> record.setStoreName(storeMap.get(record.getStoreId())));
    }
}
