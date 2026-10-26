package com.newzkl.platform.base.biz.store.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrFormatter;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.req.StoreAccountPayMsg;
import com.newzkl.platform.base.common.core.model.enums.CacheKey;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.biz.store.model.dto.StoreAccount;
import com.newzkl.platform.base.biz.store.model.query.StoreAccountQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreAccountRes;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreAccountRepository;
import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreAccountDAO;
import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreDAO;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreAccountDO;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreDO;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountGroupInfo;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountBaseInfo;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
@Slf4j
@RequiredArgsConstructor
public class StoreAccountRepositoryImpl extends RepositorySupport implements StoreAccountRepository {

    private final StoreAccountDAO storeAccountDAO;

    private final StoreDAO storeDAO;

    private final AccountApi accountApi;

    @Override
    public Page<StoreAccountRes> queryStoreAccountPage(StoreAccountQuery req) {
        // 创建分页对象
        Page<StoreAccountDO> sourcePage = RepositorySupport.page(req);
        if (StrUtil.isNotEmpty(req.getNickname())) {
            List<Long> memberIdList = accountApi.queryMember(req.getNickname());
            if (CollUtil.isEmpty(memberIdList)) {
                return new Page<>(sourcePage.getSize(), sourcePage.getTotal());
            }
            req.setAccountIdList(memberIdList);
        }

        // 执行分页查询
        Page<StoreAccountDO> storeAccountPage = storeAccountDAO.selectPage(sourcePage, storeAccountDAO.getLw(req));

        // 转换为响应对象列表
        List<StoreAccountRes> responseList = storeAccountPage.getRecords().stream()
                .map(x -> TransferUtils.transfer(x, StoreAccountRes.class)).collect(Collectors.toList());

        // 用户id集合
        List<Long> accountIdList = responseList.stream().map(StoreAccountRes::getAccountId).collect(Collectors.toList());
        Map<Long, AccountGroupInfo> accountMap = new HashMap<>();
        if(CollUtil.isNotEmpty(accountIdList)) {
            List<AccountGroupInfo> accountInfoList = accountApi.queryMemberByAccountIdList(accountIdList);
            accountMap = accountInfoList.stream().collect(Collectors.toMap(AccountGroupInfo::getId, v -> v));
        }

        // 门店id集合
        List<Long> storeIdList = responseList.stream().map(StoreAccountRes::getStoreId).collect(Collectors.toList());
        Map<Long, String> storeMap = new HashMap<>();
        if(CollUtil.isNotEmpty(storeIdList)) {
            List<StoreDO> storeDOList = storeDAO.selectByIds(storeIdList);
            storeMap = storeDOList.stream().collect(Collectors.toMap(StoreDO::getId, StoreDO::getName));

        }

        for (StoreAccountRes x : responseList){
            AccountGroupInfo accountGroupVO = accountMap.get(x.getAccountId());
            if (accountGroupVO != null) {
                x.setNickname(accountGroupVO.getNickname());
                x.setUsername(accountGroupVO.getPhone());
                x.setHeadImg(accountGroupVO.getHead());
            }
            x.setStoreName(storeMap.get(x.getStoreId()));
        }

        // 构建新的 Page 对象
        Page<StoreAccountRes> resultPage = new Page<>();
        resultPage.setRecords(responseList);
        resultPage.setTotal(storeAccountPage.getTotal());
        resultPage.setSize(storeAccountPage.getSize());
        resultPage.setCurrent(storeAccountPage.getCurrent());
        resultPage.setPages(storeAccountPage.getPages());

        return resultPage;
    }

    @Override
    public void createStoreAccount(StoreAccount storeAccount) {
        try {
            insertStoreAccount(storeAccount);
        } catch (Exception e) {
            log.error("用户关联门店失败", e);
        }
    }

    /**
     * 插入门店客户关系: 账号与门店均存在才落库, 同一门店与账号不重复
     *
     * @param storeAccount 门店客户关系
     */
    private void insertStoreAccount(StoreAccount storeAccount) {
        if (storeAccount.getStoreId() == null || storeAccount.getAccountId() == null) {
            log.warn("门店客户关系跳过: 门店或账号为空, storeId: {}, accountId: {}",
                    storeAccount.getStoreId(), storeAccount.getAccountId());
            return;
        }
        AccountBaseInfo accountInfo = accountApi.accountInfo(storeAccount.getAccountId());
        StoreDO storeDO = storeDAO.selectById(storeAccount.getStoreId());
        if (accountInfo == null || storeDO == null) {
            log.warn("门店客户关系跳过: 账号或门店不存在, accountId: {}, storeId: {}",
                    storeAccount.getAccountId(), storeAccount.getStoreId());
            return;
        }

        // 查询是否已经有关系
        StoreAccountQuery existsQuery = new StoreAccountQuery();
        existsQuery.setStoreId(storeAccount.getStoreId());
        existsQuery.setAccountId(storeAccount.getAccountId());
        boolean exists = storeAccountDAO.exists(storeAccountDAO.getLw(existsQuery));
        if (exists) {
            return;
        }

        StoreAccountDO storeAccountDO = TransferUtils.transfer(storeAccount, StoreAccountDO::new);
        storeAccountDO.setChannelId(storeDO.getChannelId());
        if (storeAccountDO.getIsDefault() == null) {
            // 首次绑定(该账号尚无任何门店)落默认, 之后新增的门店关系均为非默认
            StoreAccountQuery boundQuery = new StoreAccountQuery();
            boundQuery.setAccountId(storeAccount.getAccountId());
            boolean bound = storeAccountDAO.exists(storeAccountDAO.getLw(boundQuery));
            storeAccountDO.setIsDefault(bound ? CommonEnum.YesOrNo.NO : CommonEnum.YesOrNo.YES);
        }
        storeAccountDAO.insert(storeAccountDO);

        // 更新用户关联门店缓存，默认类型放第一个
        refreshStoreAccountCache(storeAccount.getAccountId());
    }

    /**
     * 刷新用户关联门店缓存，默认类型(relationType=0)放第一个
     */
    private void refreshStoreAccountCache(Long accountId) {
        // 查询用户所有关联的门店，按relationType排序，默认类型(0)放前面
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
    public void updateStoreAccount(StoreAccount storeAccount) {
        storeAccountDAO.updateById(TransferUtils.transfer(storeAccount, StoreAccountDO::new));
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
        StoreAccountDO bound = getOne(storeAccountDAO, storeAccountDAO.getLw(boundQuery));
        if (bound != null) {
            StoreAccountDO update = new StoreAccountDO();
            update.setId(bound.getId());
            update.setLastPayTime(payTime);
            update.setLastPayAmount(storeAccountPayMsg.getPayAmount());
            storeAccountDAO.updateById(update);
            return;
        }

        StoreAccount storeAccount = new StoreAccount();
        storeAccount.setStoreId(storeAccountPayMsg.getStoreId());
        storeAccount.setAccountId(accountId);
        storeAccount.setLastPayTime(payTime);
        storeAccount.setLastPayAmount(storeAccountPayMsg.getPayAmount());
        insertStoreAccount(storeAccount);
    }

    @Override
    public Long getDefaultStoreId(Long accountId) {
        StoreAccountQuery query = new StoreAccountQuery();
        query.setAccountId(accountId);
        query.setIsDefault(CommonEnum.YesOrNo.YES);
        StoreAccountDO storeAccountDO = getOne(storeAccountDAO, storeAccountDAO.getLw(query));
        return storeAccountDO == null ? null : storeAccountDO.getStoreId();
    }

    @Override
    public Map<Long, Integer> storeAccountCount(List<Long> storeIdList) {
        if (CollUtil.isEmpty(storeIdList)) {
            return Collections.emptyMap();
        }
        StoreAccountQuery query = new StoreAccountQuery();
        query.setStoreIdList(storeIdList);
        List<StoreAccountDO> list = storeAccountDAO.selectList(storeAccountDAO.getLw(query));
        if (list == null || list.isEmpty()) {
            return Collections.emptyMap(); // 返回不可修改的空Map
        }

        return list.stream()
                .filter(account -> account.getStoreId() != null) // 过滤null的storeId
                .collect(Collectors.groupingBy(
                        StoreAccountDO::getStoreId,
                        Collectors.collectingAndThen(
                                Collectors.counting(),
                                Long::intValue // 将Long转换为Integer
                        )
                ));
    }
}
