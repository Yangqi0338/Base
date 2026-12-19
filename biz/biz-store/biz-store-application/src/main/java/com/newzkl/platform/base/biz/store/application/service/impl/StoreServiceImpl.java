package com.newzkl.platform.base.biz.store.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.store.model.dto.StoreExtInfo;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreCategoryQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreCategoryRes;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreCategoryRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.store.application.service.StoreService;
import com.newzkl.platform.base.biz.store.domain.adapt.api.*;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreAccountDomain;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreBankAccountDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreOrderInfo;
import com.newzkl.platform.base.biz.store.model.req.StoreOrderPayReq;
import com.newzkl.platform.base.biz.store.model.req.StoreOrderPayRes;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Identity;

/**
 * 门店应用服务实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class StoreServiceImpl implements StoreService {

    private final StoreDomain storeDomain;
    private final StoreAccountDomain storeAccountDomain;
    private final ChannelApi channelApi;
    private final UserFollowApi userFollowApi;
    private final PayApi payApi;
    private final GoodsSeatApi goodsSeatApi;
    private final AccountApi accountApi;
    private final PurseApi purseApi;
    private final StoreGoodsRepository storeGoodsRepository;
    private final StoreCategoryRepository storeCategoryRepository;

    @Override
    public Page<StoreRes> storePage(StoreQuery query) {
        if (StrUtil.isNotBlank(query.getPhone())) {
            List<Long> accountIds = accountApi.queryAccountIdsByPhone(query.getPhone());
            List<Long> resolvedIds = accountIds == null ? List.of() : accountIds.stream()
                    .filter(Objects::nonNull).distinct().toList();
            if (resolvedIds.isEmpty()) {
                return emptyStorePage(query);
            }
            if (CollUtil.isNotEmpty(query.getChannelIdList())) {
                List<Long> requestedIds = query.getChannelIdList().stream().filter(Objects::nonNull).toList();
                List<Long> intersectedIds = resolvedIds.stream().filter(requestedIds::contains).toList();
                if (intersectedIds.isEmpty()) {
                    return emptyStorePage(query);
                }
                query.setChannelIdList(new ArrayList<>(intersectedIds));
            } else {
                query.setChannelIdList(new ArrayList<>(resolvedIds));
            }
        }
        Page<StoreRes> page = storeDomain.storePage(query);
        if (page == null || CollUtil.isEmpty(page.getRecords())) {
            return page;
        }
        enrichStorePage(page.getRecords());
        return page;
    }

    /**
     * 按当前页门店批量补充账号资料、自营标识、会员数、在售商品数与历史类目名称
     *
     * @param records 当前页门店
     */
    private void enrichStorePage(List<StoreRes> records) {
        List<Long> storeIds = records.stream().map(StoreRes::getId)
                .filter(Objects::nonNull).distinct().toList();
        List<Long> channelIds = records.stream().map(StoreRes::getChannelId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, AccountInfo> accountMap = channelIds.isEmpty() ? Collections.emptyMap()
                : accountApi.queryAccountsByIds(channelIds);
        Map<Long, Integer> customerCountMap = storeIds.isEmpty() ? Collections.emptyMap()
                : storeAccountDomain.storeAccountCount(storeIds);
        Map<Long, Integer> goodsCountMap = countListedSpu(storeIds);
        Map<Long, String> fallbackCategoryNames = resolveFallbackCategoryNames(records);
        Long currentAccountId = SecurityUtils.getAccountId();
        for (StoreRes record : records) {
            AccountInfo account = record.getChannelId() == null || accountMap == null
                    ? null : accountMap.get(record.getChannelId());
            if (account != null) {
                record.setPhone(account.getPhone());
                record.setLastLoginTime(account.getLastLoginTime());
            }
            record.setSelfOperated(currentAccountId != null && currentAccountId.equals(record.getChannelId()));
            record.setTotalCustomers(countOf(customerCountMap, record.getId()));
            record.setListedGoodsCount(countOf(goodsCountMap, record.getId()));
            boolean categoryNameBlank = record.getExtInfo() == null
                    || StrUtil.isBlank(record.getExtInfo().getCategoryName());
            if (categoryNameBlank && record.getCategoryId() != null) {
                String categoryName = fallbackCategoryNames.get(record.getCategoryId());
                if (StrUtil.isNotBlank(categoryName)) {
                    if (record.getExtInfo() == null) {
                        record.setExtInfo(new StoreExtInfo());
                    }
                    record.getExtInfo().setCategoryName(categoryName);
                }
            }
        }
    }

    /**
     * 按门店统计当前已上架的不同 SPU 数
     *
     * @param storeIds 门店ID列表
     * @return 门店ID -> 已上架 SPU 数
     */
    private Map<Long, Integer> countListedSpu(List<Long> storeIds) {
        if (CollUtil.isEmpty(storeIds)) {
            return Collections.emptyMap();
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setStoreIds(new ArrayList<>(storeIds));
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setState(StoreGoodsEnum.State.LISTED);
        query.resetQueryList();
        List<StoreGoodsDTO> rows = storeGoodsRepository.queryDistributionsList(query);
        if (CollUtil.isEmpty(rows)) {
            return Collections.emptyMap();
        }
        Map<Long, Set<Long>> spuIdsByStore = new HashMap<>();
        for (StoreGoodsDTO row : rows) {
            if (row == null || row.getStoreId() == null || row.getSpuId() == null) {
                continue;
            }
            spuIdsByStore.computeIfAbsent(row.getStoreId(), key -> new HashSet<>()).add(row.getSpuId());
        }
        Map<Long, Integer> result = new HashMap<>();
        spuIdsByStore.forEach((storeId, spuIds) -> result.put(storeId, spuIds.size()));
        return result;
    }

    /**
     * 为分类名称为空的记录按分类ID批量查询门店分类名称
     *
     * @param records 当前页门店
     * @return 分类ID -> 分类名称
     */
    private Map<Long, String> resolveFallbackCategoryNames(List<StoreRes> records) {
        List<Long> categoryIds = records.stream()
                .filter(record -> record != null && record.getCategoryId() != null
                        && (record.getExtInfo() == null
                        || StrUtil.isBlank(record.getExtInfo().getCategoryName())))
                .map(StoreRes::getCategoryId)
                .distinct()
                .toList();
        if (categoryIds.isEmpty()) {
            return Collections.emptyMap();
        }
        StoreCategoryQuery query = new StoreCategoryQuery();
        query.setIdList(new ArrayList<>(categoryIds));
        query.resetQueryList();
        List<StoreCategoryRes> categories = storeCategoryRepository.queryList(query);
        if (CollUtil.isEmpty(categories)) {
            return Collections.emptyMap();
        }
        Map<Long, String> result = new HashMap<>();
        for (StoreCategoryRes category : categories) {
            if (category != null && category.getId() != null && StrUtil.isNotBlank(category.getName())) {
                result.putIfAbsent(category.getId(), category.getName());
            }
        }
        return result;
    }

    /**
     * 构建空门店分页
     *
     * @param query 查询条件
     * @return 空分页结果
     */
    private Page<StoreRes> emptyStorePage(StoreQuery query) {
        int pageNo = query.getPageNo() == null ? 1 : query.getPageNo();
        int pageSize = query.getPageSize() == null ? 10 : query.getPageSize();
        return new Page<>(pageNo, pageSize, 0);
    }

    /**
     * 读取计数, 缺失返回 0
     *
     * @param counts 计数映射
     * @param key    门店ID
     * @return 计数
     */
    private int countOf(Map<Long, Integer> counts, Long key) {
        if (counts == null || key == null) {
            return 0;
        }
        return counts.getOrDefault(key, 0);
    }

    @Override
    public StoreRes store(Long storeId) {
        StoreDTO storeDTO = storeDomain.store(storeId);
        StoreRes storeVO = TransferUtils.transfer(storeDTO, StoreRes::new);
        if (storeVO != null) {
            storeVO.setFanNumber(userFollowApi.countFollower(storeId));
            // 门店销量取 BI 回写的历史累计真实销量, 从未产生已支付售出时返回 0
            storeVO.setStoreSaleNum(storeDTO == null || storeDTO.getTotalSellNum() == null
                    ? 0L : storeDTO.getTotalSellNum());
            storeVO.setPayOrderCount(storeDTO == null || storeDTO.getTotalPayOrderCount() == null
                    ? 0L : storeDTO.getTotalPayOrderCount());
            storeVO.setTotalPayAmount(storeDTO == null || Money.isNull(storeDTO.getTotalPayAmount())
                    ? Money.ZERO : storeDTO.getTotalPayAmount());
            storeVO.setTotalCustomers(storeAccountDomain.storeAccountCount(List.of(storeId))
                    .getOrDefault(storeId, 0));
            // 商品席位归渠道商账号所有, store.channelId 缺省时与 store.id 同值
            Long channelId = storeVO.getChannelId() != null ? storeVO.getChannelId() : storeId;
            GoodsSeatBalanceInfo seatInfo = goodsSeatApi.queryChannelGoodsSeat(channelId);
            storeVO.setGoodsSlot(seatInfo.getTotal());
            storeVO.setLeftGoodsSlot(seatInfo.getLeft());
            Map<Long, AccountInfo> accountMap = channelId == null ? Collections.emptyMap()
                    : accountApi.queryAccountsByIds(List.of(channelId));
            AccountInfo account = accountMap == null ? null : accountMap.get(channelId);
            if (account != null) {
                storeVO.setPhone(account.getPhone());
                storeVO.setLastLoginTime(account.getLastLoginTime());
            }
            Long currentAccountId = SecurityUtils.getAccountId();
            storeVO.setSelfOperated(currentAccountId != null && currentAccountId.equals(channelId));
            storeVO.setListedGoodsCount(countOf(countListedSpu(List.of(storeId)), storeId));
            storeVO.setPurchaseBalance(purseApi.queryChannelPurchaseBalance(channelId));
            StoreBankAccountDTO bankAccount = purseApi.queryStoreBankAccount(channelId);
            if (bankAccount != null) {
                storeVO.setBankNo(bankAccount.getBankNo());
                storeVO.setUserStatus(bankAccount.getUserStatus());
                storeVO.setAccountName(bankAccount.getAccountName());
            }
        }
        return storeVO;
    }

    @Override
    public StoreRes storeByChannel(Long channelId) {
        StoreDTO storeDTO = storeDomain.getStoreByChannelId(channelId);
        // 查无门店返回 null, 保证调用方未开通判定 (Supplier 版 transfer 对 null 源会 new 空对象)
        if (storeDTO == null) {
            return null;
        }
        return TransferUtils.transfer(storeDTO, StoreRes::new);
    }

    @Override
    public StoreOrderPayRes orderPay(StoreOrderPayReq storeOrderPayReq) {
        PaymentEnum.PayType payType = storeOrderPayReq.getPayType();
        Long accountId = storeOrderPayReq.getAccountId();
        StoreOrderPayReq.StoreInfo storeInfo = storeOrderPayReq.getStoreInfo();

        // 是否有门店
        // 是否是用户或者渠道商
        List<Identity> identityList = SecurityUtils.getIdentityList();
        boolean isChannel = identityList.contains(Identity.CHANNEL);
        boolean isMember = identityList.contains(Identity.MEMBER);
        OrderPayReq orderPayReq = new OrderPayReq();
        if (isChannel || isMember) {
            CommonEnum.YesOrNo storePermission = channelApi.getStorePermission(accountId);
            // null 为历史渠道行默认值缺失, 保留身份判定的 isChannel; 仅 NO 明确进入可购买分支
            if (CommonEnum.YesOrNo.YES == storePermission) {
                ThrowsException.exception(BaseErrorCode.EXIST_DATA, "门店已开通");
            } else if (CommonEnum.YesOrNo.NO == storePermission) {
                isChannel = true;
            }
        }
        ThrowsException.isFalse(isChannel && !isMember, BaseErrorCode.OPERATE_FAIL, "未知的身份");

        ChannelConfigVO channelConfigVO = channelApi.getConfig();
        Money storePrice = channelConfigVO.getSystemPrice();

        // 微信支付宝支付
        StoreOrderInfo storeOrderInfo = BeanUtil.copyProperties(storeInfo, StoreOrderInfo.class);
        storeOrderInfo.setIsChannel(isChannel);


        orderPayReq.setConsumeType(EarningsEnum.ConsumeType.STORE);
        orderPayReq.setOrderAmount(storePrice);
        orderPayReq.setPayAmount(storePrice);
        orderPayReq.setOrderInfo(JSONUtil.toJsonStr(storeOrderInfo));
        orderPayReq.setGoodsInfo("数智门店购买");
        orderPayReq.setAccountId(accountId);
        orderPayReq.setAccountName(SecurityUtils.getUsername());
        orderPayReq.setPayType(payType);
        orderPayReq.setIdentity(isChannel ? Identity.CHANNEL : Identity.MEMBER);
        return payApi.orderPay(orderPayReq);
    }
}
