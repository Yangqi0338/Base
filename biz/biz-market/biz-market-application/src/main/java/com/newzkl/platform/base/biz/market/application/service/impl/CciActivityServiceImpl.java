package com.newzkl.platform.base.biz.market.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.application.service.CciActivityService;
import com.newzkl.platform.base.biz.market.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.biz.market.domain.cci.service.CciActivityDomain;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityAggregateDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciChannelGoodsDTO;
import com.newzkl.platform.base.biz.market.model.query.cci.CciActivityQuery;
import com.newzkl.platform.base.biz.market.model.query.cci.CciChannelGoodsQuery;
import com.newzkl.platform.base.biz.market.model.req.cci.CciActivityGoodsRemoveReq;
import com.newzkl.platform.base.biz.market.model.req.cci.CciActivityGoodsReq;
import com.newzkl.platform.base.biz.market.model.req.cci.CciActivitySaveReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

/**
 * CCI 分销活动管理端服务实现 (编排层)
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class CciActivityServiceImpl implements CciActivityService {

    private final CciActivityDomain cciActivityDomain;
    private final StoreGoodsApi storeGoodsApi;

    @Override
    public Page<CciActivityDTO> page(CciActivityQuery query) {
        Page<CciActivityDTO> page = cciActivityDomain.page(query);
        page.getRecords().forEach(row -> row.setGoodsCount(cciActivityDomain.goodsCount(row.getId())));
        return page;
    }

    @Override
    public CciActivityAggregateDTO detail(Long id) {
        CciActivityAggregateDTO aggregate = cciActivityDomain.detailAggregate(id);
        if (aggregate == null) {
            throw new PlatformException(BaseErrorCode.CUSTOM, "CCI分销活动不存在");
        }
        aggregate.setGoods(cciActivityDomain.listGoods(id));
        return aggregate;
    }

    @Override
    public Long create(CciActivitySaveReq req) {
        return cciActivityDomain.create(req);
    }

    @Override
    public void update(CciActivitySaveReq req) {
        cciActivityDomain.update(req);
    }

    @Override
    public void pause(Long id) {
        cciActivityDomain.pause(id);
    }

    @Override
    public void resume(Long id) {
        cciActivityDomain.resume(id);
    }

    @Override
    public void invalid(Long id) {
        cciActivityDomain.invalid(id);
    }

    @Override
    public Page<CciChannelGoodsDTO> channelGoods(CciChannelGoodsQuery query) {
        Page<CciChannelGoodsDTO> page = storeGoodsApi.pageChannelSelectedSpu(query);
        Set<Long> activitySpuIds = new HashSet<>(cciActivityDomain.validSpuIds(query.getActivityId()));
        page.getRecords().forEach(row -> row.setInActivity(activitySpuIds.contains(row.getSpuId())));
        return page;
    }

    @Override
    public int addGoods(CciActivityGoodsReq req) {
        return cciActivityDomain.addGoods(req.getActivityId(), req.getGoods());
    }

    @Override
    public void removeGoods(CciActivityGoodsRemoveReq req) {
        cciActivityDomain.removeGoods(req.getActivityId(), req.getGoodsRowIds());
    }
}
