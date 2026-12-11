package com.newzkl.platform.base.biz.market.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.application.service.MarketRelationService;
import com.newzkl.platform.base.biz.market.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.model.dto.market.ChannelDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;
import com.newzkl.platform.base.biz.market.model.req.market.ClientBindMarketReq;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketRelationVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 市场-渠道商关联关系应用服务实现
 *
 * @author KC
 */
@Slf4j
@Service
@Slf4j
@RequiredArgsConstructor
public class MarketRelationServiceImpl implements MarketRelationService {

    private final ChannelApi channelApi;
    private final SupplierApi supplierApi;
    private final MarketDomain marketDomain;

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<MarketRelationVO> queryMarketUserPage(MarketRelationQuery query) {
        ThrowsException.isTrue(CollUtil.isEmpty(query.getMarketIdList()), BaseErrorCode.PARAM, "市场ID不能为空");
        // 1. 分页查询渠道商列表(跨域出站)
        Page<MarketRelationVO> result = new Page<>();
        if (query.getRelationType() == GoodsRelationEnum.GoodsRelation.MARKET_CHANNEL) {
            result = TransferUtils.transferPage(channelApi.channelPage(query), this::toRelationVO);
        } else if (query.getRelationType() == GoodsRelationEnum.GoodsRelation.MARKET_SUPPLIER) {
            result = TransferUtils.transferPage(supplierApi.supplierPage(query), this::toRelationVO);
        }
        List<MarketRelationVO> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> targetIdList = CollUtil.map(records, MarketRelationVO::getId, true);
            query.setTargetIdList(targetIdList);

            Map<Long, MarketRelationVO> map = marketDomain.queryMarketUser(query).stream().collect(CommonUtil.toMap(MarketRelationVO::getId));
            // 3. 组合: 分页骨架沿用渠道商分页, 逐行补绑定信息
            records.forEach(it-> {
                it.setBindTime(map.getOrDefault(it.getId(), new MarketRelationVO()).getBindTime());
            });
        }
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindChannelToSupplierMarkets(Long channelId, Long supplierId) {
        List<MarketChannelRelationDTO> supplierMarkets = marketDomain.querySupplierMarkets(supplierId);
        if (CollUtil.isNotEmpty(supplierMarkets)) {
            for (MarketChannelRelationDTO supplierMarket : supplierMarkets) {
                ClientBindMarketReq req = new ClientBindMarketReq();
                req.setMarketId(supplierMarket.getMarketId());
                req.setUserId(channelId);
                marketDomain.appChannelBindMarket(req);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createExclusiveMarket(MarketDTO market, Long channelId) {
        ThrowsException.isNull(market, BaseErrorCode.PARAM, "市场数据不能为空");
        ThrowsException.isNull(channelId, BaseErrorCode.PARAM, "渠道账号不能为空");
        market.setMarketType(MarketEnum.MarketTypeEnum.EXCLUSIVE);
        marketDomain.saveMarket(market);

        ClientBindMarketReq bindReq = new ClientBindMarketReq();
        bindReq.setMarketId(market.getId());
        bindReq.setUserId(channelId);
        marketDomain.appChannelBindMarket(bindReq);
        return market.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishSpuToExclusiveMarket(Long channelId, Long spuId) {
        ThrowsException.isNull(channelId, BaseErrorCode.PARAM, "渠道账号ID不能为空");
        ThrowsException.isNull(spuId, BaseErrorCode.PARAM, "SPU ID不能为空");
        Long marketId = marketDomain.queryExclusiveMarketId(channelId);
        if (marketId == null) {
            log.warn("[MarketRelation] 渠道 {} 未找到专属市场, SPU {}", channelId, spuId);
            return;
        }
        if (marketDomain.existsMarketGoods(marketId, spuId)) {
            return;
        }
        marketDomain.createMarketGoods(marketId, spuId);
    }

    /**
     * 组装单条关联关系
     *
     * @param channel 渠道商
     * @return 关联关系
     */
    private MarketRelationVO toRelationVO(ChannelDTO channel) {
        MarketRelationVO vo = new MarketRelationVO();
        vo.setId(channel.getId());
        vo.setUserName(channel.getName());
        vo.setHeadImg(channel.getHeadImg());
        return vo;
    }

    /**
     * 组装单条关联关系
     *
     * @param supplier 供应商
     * @return 关联关系
     */
    private MarketRelationVO toRelationVO(SupplierOutVO supplier) {
        MarketRelationVO vo = new MarketRelationVO();
        vo.setId(supplier.getId());
        vo.setUserName(supplier.getName());
        vo.setHeadImg(supplier.getHeadImg());
        return vo;
    }

}
