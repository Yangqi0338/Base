package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Opt;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.store.entity.Store;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreCategory;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreStyle;
import com.newzkl.platform.base.biz.store.model.store.query.StoreCategoryQuery;
import com.newzkl.platform.base.biz.store.model.store.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.store.req.StoreSaveReq;
import com.newzkl.platform.base.biz.store.model.store.res.StoreCategoryRes;
import com.newzkl.platform.base.biz.store.model.store.res.StoreSearchRes;
import com.newzkl.platform.base.biz.store.model.store.res.StoreRes;
import com.newzkl.platform.base.biz.store.domain.store.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.domain.store.repository.StoreStyleRepository;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreCategoryDomain;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author muc_fang
 * @Description: 订单
 * @date 2024/1/3115:56
 */
@Service
public class StoreDomainImpl implements StoreDomain {

    @Autowired
    private StoreRepository storeRepository;
    @Autowired
    private StoreStyleRepository storeStyleRepository;
    @Autowired
    @Lazy
    private StoreCategoryDomain storeCategoryDomain;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long storeSave(StoreSaveReq storeSaveReq) {
        Store item = TransferUtils.transfer(storeSaveReq, Store::new, (c, v)->{
            if(c.getId() == null){
                v.setId(SnowflakeGenerator.getSnowflakeId());
            }else {
                //主营门店将ID赋值给商户ID
                v.setMerchantId(c.getId());
                v.setChannelId(c.getId());
            }
            v.setLogo("https://zztp.zzxyg88.com/stores/storeLogo.png");
        });
        // 新建默认模板
        StoreStyle storeStyle = storeStyleRepository.copyStyle(null);
        //插入新增的模板id
        item.setStyleCode(storeStyle.getStyleCode());
        return storeRepository.storeSave(item);
    }

    @Override
    public int storeEdit(Long id, StoreSaveReq storeSaveReq) {
        Store item = TransferUtils.transfer(storeSaveReq, Store::new, (c, v)->{
            v.setId(id);
        });
        return storeRepository.storeEdit(item);
    }

    @Override
    public int storeUpdate(Store store) {
        return storeRepository.storeEdit(store);
    }

    @Override
    public Store getStoreByChannelId(Long channelId) {
        return storeRepository.storeByChannelId(channelId);
    }

    @Override
    public List<Store> storeList(List<Long> storeIdList) {
        return storeRepository.storeList(storeIdList);
    }

    @Override
    public Page<StoreSearchRes> storeSearchPage(StoreQuery storeQueryReq) {
        return storeRepository.storeSearchPage(storeQueryReq);
    }

    @Override
    public List<Store> getStoreList(Store store) {
        return storeRepository.getStoreList(store);
    }

    @Override
    public int storeDelete(List<Long> storeIdList) {
        return storeRepository.storeDelete(storeIdList);
    }

    @Override
    public Store store(Long storeId) {
        Store store = storeRepository.store(storeId);
        if(store != null) {
            StoreCategory detail = storeCategoryDomain.detail(store.getType());
            store.setTypeName(Opt.ofNullable(detail).map(StoreCategory::getName).orElse(""));
        }
        return store;
    }


    @Override
    public Page<StoreRes> storePage(StoreQuery storeQueryReq) {
        Page<StoreRes> page = storeRepository.storePage(storeQueryReq);
        if (CollUtil.isNotEmpty(page.getRecords())) {
            // 按门店分类 id 批量查 StoreCategory, 填充分类名称
            List<Long> typeIds = page.getRecords().stream()
                    .map(StoreRes::getType).filter(Objects::nonNull).distinct().collect(Collectors.toList());
            if (CollUtil.isNotEmpty(typeIds)) {
                StoreCategoryQuery categoryQuery = new StoreCategoryQuery();
                categoryQuery.setIdList(typeIds);
                Map<Long, String> nameMap = storeCategoryDomain.queryList(categoryQuery).stream()
                        .collect(Collectors.toMap(StoreCategoryRes::getId, StoreCategoryRes::getName));
                page.getRecords().forEach(v -> v.setTypeName(nameMap.getOrDefault(v.getType(), "")));
            }
        }
        return page;
    }

    @Override
    public void cancelModelShop() {
        storeRepository.cancelModelShop();
    }
}
