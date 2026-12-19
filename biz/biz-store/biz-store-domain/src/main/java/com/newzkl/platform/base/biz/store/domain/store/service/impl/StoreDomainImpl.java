package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionRandomInfo;
import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreEventApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreMessageApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreCategoryRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreCategory;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreExtInfo;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreReq;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.biz.store.model.res.StoreSearchRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author muc_fang
 * @Description: 门店领域服务实现
 * @date 2024/1/3115:56
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StoreDomainImpl implements StoreDomain {

    private final StoreRepository storeRepository;
    private final UserFollowApi userFollowApi;
    private final StoreMessageApi storeMessageApi;
    private final StoreCategoryRepository storeCategoryRepository;
    private final StoreEventApi storeEventApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long storeSave(StoreReq storeReq) {
        StoreDTO existing = findExistingStore(storeReq.getId());
        boolean creating = existing == null;
        StoreDTO item = TransferUtils.transfer(storeReq, StoreDTO::new);
        item.setCategoryId(storeReq.getType());
        Long categoryId = storeReq.getType() != null || existing == null
                ? storeReq.getType() : existing.getCategoryId();
        item.setExtInfo(mergeExtInfo(storeReq, existing, categoryId));
        Long storeId = storeRepository.storeSave(item);
        if (creating && storeId != null) {
            storeMessageApi.publishStoreOpened(storeId, item.getChannelId());
            // 门店创建成功埋点: BI 数字底座「接入经营主体」门店主体 +1(事件自包含, 不依赖事务提交后数据)
            storeEventApi.opened(storeId, LocalDateTime.now());
        }
        return storeId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int storeEdit(StoreReq storeReq) {
        StoreDTO existing = findExistingStore(storeReq.getId());
        StoreDTO item = TransferUtils.transfer(storeReq, StoreDTO::new);
        item.setCategoryId(storeReq.getType());
        Long categoryId = storeReq.getType() != null || existing == null
                ? storeReq.getType() : existing.getCategoryId();
        item.setExtInfo(mergeExtInfo(storeReq, existing, categoryId));
        return storeRepository.storeEdit(item);
    }

    /**
     * 按主键查询已存在门店
     *
     * @param storeId 门店主键
     * @return 已存在门店, 不存在或主键为空返回 null
     */
    private StoreDTO findExistingStore(Long storeId) {
        if (storeId == null) {
            return null;
        }
        StoreQuery query = new StoreQuery();
        query.setId(storeId);
        return storeRepository.store(query);
    }

    /**
     * 合并门店扩展信息: 保留已有负责人与分类, 写入本次变更与分类名称
     *
     * @param storeReq   门店保存请求
     * @param existing   原门店, 新建为 null
     * @param categoryId 本次生效的分类ID
     * @return 合并后的扩展信息, 无需写入时返回 null
     */
    private StoreExtInfo mergeExtInfo(StoreReq storeReq, StoreDTO existing, Long categoryId) {
        StoreExtInfo extInfo = existing != null && existing.getExtInfo() != null
                ? TransferUtils.transfer(existing.getExtInfo(), StoreExtInfo::new) : null;
        boolean hasContact = storeReq.getContactName() != null || storeReq.getContactPhone() != null;
        if (hasContact && extInfo == null) {
            extInfo = new StoreExtInfo();
        }
        if (extInfo != null) {
            if (storeReq.getContactName() != null) {
                extInfo.setContactName(storeReq.getContactName());
            }
            if (storeReq.getContactPhone() != null) {
                extInfo.setContactPhone(storeReq.getContactPhone());
            }
        }
        if (categoryId == null) {
            return extInfo;
        }
        String categoryName = resolveCategoryName(categoryId);
        if (extInfo == null && categoryName == null) {
            return null;
        }
        if (extInfo == null) {
            extInfo = new StoreExtInfo();
        }
        extInfo.setCategoryName(categoryName);
        return extInfo;
    }

    /**
     * 按分类ID查询门店分类名称
     *
     * @param categoryId 门店分类ID
     * @return 分类名称, 分类不存在返回 null
     */
    private String resolveCategoryName(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        StoreCategory category = storeCategoryRepository.detail(categoryId);
        return category == null ? null : category.getName();
    }

    @Override
    public StoreDTO getStoreByChannelId(Long channelId) {
        StoreQuery query = new StoreQuery();
        query.setChannelId(channelId);
        return storeRepository.store(query);
    }

    @Override
    public List<StoreDTO> storeListByChannel(Long channelId) {
        if (channelId == null) {
            return new ArrayList<>();
        }
        StoreQuery query = new StoreQuery();
        query.setChannelId(channelId);
        return storeRepository.storeList(query);
    }

    @Override
    public long storeCount() {
        return storeRepository.storeCount();
    }

    @Override
    public Page<StoreSearchRes> storeSearchPage(StoreQuery query) {
        return TransferUtils.transferPage(this.storePage(query), StoreSearchRes::new);
    }

    @Override
    public StoreDTO store(Long storeId) {
        StoreQuery query = new StoreQuery();
        query.setId(storeId);
        return storeRepository.store(query);
    }

    @Override
    public Page<StoreRes> storePage(StoreQuery storeQueryReq) {
        return TransferUtils.transferPage(storeRepository.storePage(storeQueryReq), StoreRes.class, (source, target) -> {
            target.setFanNumber(userFollowApi.countFollower(source.getChannelId()));
            // 门店销量取 BI 回写的历史累计真实销量, 从未产生已支付售出时返回 0
            target.setStoreSaleNum(source.getTotalSellNum() == null ? 0L : source.getTotalSellNum());
            target.setPayOrderCount(source.getTotalPayOrderCount() == null ? 0L : source.getTotalPayOrderCount());
            target.setTotalPayAmount(Money.isNull(source.getTotalPayAmount()) ? Money.ZERO : source.getTotalPayAmount());
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void increaseTotalSellNum(List<SkuOrderMessageVO> skuOrderList) {
        if (CollUtil.isEmpty(skuOrderList)) {
            return;
        }
        Map<Long, Long> storeDeltaMap = new HashMap<>();
        for (SkuOrderMessageVO item : skuOrderList) {
            if (item == null || item.getStoreId() == null
                    || item.getCount() == null || item.getCount() <= 0) {
                continue;
            }
            storeDeltaMap.merge(item.getStoreId(), item.getCount().longValue(), Long::sum);
        }
        storeDeltaMap.forEach(storeRepository::increaseTotalSellNum);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void increasePayStats(Long storeId, Money payAmount) {
        if (storeId == null) {
            return;
        }
        storeRepository.increasePayStats(storeId, payAmount);
    }
}
