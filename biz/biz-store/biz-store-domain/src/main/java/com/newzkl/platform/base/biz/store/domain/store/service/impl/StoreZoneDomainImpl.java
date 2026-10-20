package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreZoneRepository;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreZoneDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreZone;
import com.newzkl.platform.base.biz.store.model.query.StoreZoneQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreZoneCreateReq;
import com.newzkl.platform.base.biz.store.model.req.StoreZoneUpdateReq;
import com.newzkl.platform.base.biz.store.model.res.StoreZoneRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreZoneEnum;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 门店专区
 *
 * <p>专区头与商品快照共用 {@code store_zone} 单表：头行 {@code dataType=LOCAL}，
 * 快照行 {@code dataType=GOODS} 且 {@code pid=头行 id}。</p>
 *
 * @author KC
 */
@Service
@lombok.RequiredArgsConstructor
public class StoreZoneDomainImpl implements StoreZoneDomain {

    private final StoreZoneRepository storeZoneRepository;

    @Override
    public Page<StoreZoneRes> storeZonePage(StoreZoneQuery req) {
        return storeZoneRepository.storeZonePage(req);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(StoreZoneCreateReq req) {
        StoreZone storeZone = TransferUtils.transfer(req, StoreZone::new);
        storeZone.setCreateId(SecurityUtils.getAccountId());
        storeZone.setCreateName(SecurityUtils.getNickName());
        storeZone.setZoneCode(BusinessCodeUtil.generate(BusinessType.STORE_SPECIAL_ZONE));
        storeZone.setDataType(StoreZoneEnum.Type.LOCAL);
        storeZone.setPid(0L);
        storeZone.setBackgroundImages(StrUtil.join(",", req.getBackgroundImageList()));
        storeZone.setGoodsNum(req.getStoreZoneGoodsList().size());
        storeZone.setOrderNum(0);
        storeZoneRepository.create(storeZone);

        // 商品快照行：pid 关联专区头，门店信息随行落快照
        List<StoreZone> goodsList = req.getStoreZoneGoodsList().stream()
                .map(goods -> {
                    StoreZone snapshot = TransferUtils.transfer(goods, StoreZone::new);
                    snapshot.setDataType(StoreZoneEnum.Type.GOODS);
                    snapshot.setPid(storeZone.getId());
                    return snapshot;
                })
                .toList();
        storeZoneRepository.batchCreateGoods(goodsList);
    }

    @Override
    public void update(StoreZoneUpdateReq req) {
        storeZoneRepository.update(TransferUtils.transfer(req, StoreZone::new));
    }

    /**
     * 新增商品个数
     */
    @Override
    public void increaseGoodsNum(String storeZoneCode, Integer increaseNum) {
        storeZoneRepository.increaseGoodsNum(storeZoneCode, increaseNum);
    }

    /**
     * 新增订单个数
     */
    @Override
    public void increaseOrderNum(String storeZoneCode, Integer increaseNum) {
        storeZoneRepository.increaseOrderNum(storeZoneCode, increaseNum);
    }
}
