package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionRandomInfo;
import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreEventApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreMessageApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreExtInfo;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreReq;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.biz.store.model.res.StoreSearchRes;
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
    private final StoreEventApi storeEventApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long storeSave(StoreReq storeReq) {
        boolean creating = isNewStore(storeReq.getId());
        StoreDTO item = TransferUtils.transfer(storeReq, StoreDTO::new);
        item.setCategoryId(storeReq.getType());
        // 仅带负责人信息时写入扩展信息, 避免样式等局部更新覆盖已有负责人
        if (storeReq.getContactName() != null || storeReq.getContactPhone() != null) {
            item.setExtInfo(TransferUtils.transfer(storeReq, StoreExtInfo::new));
        }
        Long storeId = storeRepository.storeSave(item);
        if (creating && storeId != null) {
            storeMessageApi.publishStoreOpened(storeId, item.getChannelId());
            // 门店创建成功埋点: BI 数字底座「接入经营主体」门店主体 +1(事件自包含, 不依赖事务提交后数据)
            storeEventApi.opened(storeId, LocalDateTime.now());
        }
        return storeId;
    }

    /**
     * 判断本次保存是否为新开门店
     *
     * @param storeId 门店主键，为空或库中不存在视为新开门店
     * @return 是否新开门店
     */
    private boolean isNewStore(Long storeId) {
        if (storeId == null) {
            return true;
        }
        StoreQuery query = new StoreQuery();
        query.setId(storeId);
        return storeRepository.store(query) == null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int storeEdit(StoreReq storeReq) {
        StoreDTO item = TransferUtils.transfer(storeReq, StoreDTO::new);
        item.setCategoryId(storeReq.getType());
        item.setExtInfo(TransferUtils.transfer(storeReq, StoreExtInfo::new));
        return storeRepository.storeEdit(item);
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
}
