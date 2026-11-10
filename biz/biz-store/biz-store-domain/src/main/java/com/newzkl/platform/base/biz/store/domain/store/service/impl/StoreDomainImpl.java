package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionRandomInfo;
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
    private final DistributionApi distributionApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long storeSave(StoreReq storeReq) {
        StoreDTO item = TransferUtils.transfer(storeReq, StoreDTO::new);
        item.setCategoryId(storeReq.getType());
        // 仅带负责人信息时写入扩展信息, 避免样式等局部更新覆盖已有负责人
        if (storeReq.getContactName() != null || storeReq.getContactPhone() != null) {
            item.setExtInfo(TransferUtils.transfer(storeReq, StoreExtInfo::new));
        }
        return storeRepository.storeSave(item);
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
    public Page<StoreSearchRes> storeSearchPage(StoreQuery query) {
        Page<StoreSearchRes> page = TransferUtils.transferPage(this.storePage(query), StoreSearchRes::new);

        List<StoreSearchRes> records = page.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> collect = records.stream().map(StoreSearchRes::getId).collect(Collectors.toList());
            Map<Long, List<DistributionRandomInfo>> longListMap = distributionApi.queryRandomDistributionByStoreIdList(collect, 3);
            records.forEach(v -> {
                List<DistributionRandomInfo> voList = longListMap.get(v.getId());
                List<StoreSearchRes.GoodsVO> goodsVOList = TransferUtils.transfers(voList, StoreSearchRes.GoodsVO::new, (source, target) -> {
                    target.setDistributionId(source.getId());
                });
                v.setGoodsVOList(goodsVOList);
            });
        }
        return page;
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
