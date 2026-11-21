package com.newzkl.platform.base.biz.market.application.service.impl;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.application.service.MarketChannelRelationService;
import com.newzkl.platform.base.biz.market.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.FinanceApi;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.model.dto.market.ChannelDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.market.MarketChannelRelationQuery;
import com.newzkl.platform.base.biz.market.model.req.market.ClientBindMarketReq;
import com.newzkl.platform.base.biz.market.model.req.market.MarketUserReq;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketChannelRelationVO;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketUserVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 市场-渠道商关联关系应用服务实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class MarketChannelRelationServiceImpl implements MarketChannelRelationService {

    private final ChannelApi channelApi;
    private final MarketDomain marketDomain;
    private final FinanceApi financeApi;

    @Override
    public Page<MarketChannelRelationVO> queryMarketChannelPage(MarketChannelRelationQuery query) {
        ThrowsException.isTrue(query.getMarketId() == null, BaseErrorCode.PARAM, "市场ID不能为空");
        // 1. 分页查询渠道商列表(跨域出站)
        Page<ChannelDTO> channelPage = channelApi.channelPage(query.getUserIds(), query.getChannelName(),
                query.getPageNo(), query.getPageSize());

        Map<Long, MarketUserVO> bindMap = this.marketBindMap(query, channelPage.getRecords());
        // 3. 组合: 分页骨架沿用渠道商分页, 逐行补绑定信息
        return TransferUtils.transferPage(channelPage, channel -> this.toRelationVO(channel, bindMap.get(channel.getId())));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindSupplierMarkets(Long channelId, Long supplierId) {
        List<MarketChannelRelationDTO> supplierMarkets = marketDomain.querySupplierMarkets(supplierId);
        if (CollUtil.isNotEmpty(supplierMarkets)) {
            for (MarketChannelRelationDTO supplierMarket : supplierMarkets) {
                ClientBindMarketReq req = new ClientBindMarketReq();
                req.setMarketId(supplierMarket.getMarketId());
                req.setUserId(channelId);
                marketDomain.appChannelBindMarket(req);
            }
        }
        financeApi.savePalletScope(channelId, ChannelEnum.PalletScope.BIND_MARKET);
    }

    /**
     * 取本页渠道商在该市场的绑定关系
     *
     * <p>绑定行按渠道商ID集合一次取全后建索引, 不逐行回查。</p>
     *
     * @param query    查询条件(市场ID/绑定身份)
     * @param channels 本页渠道商
     * @return 渠道商ID -> 绑定行; 无绑定返回空 Map
     */
    private Map<Long, MarketUserVO> marketBindMap(MarketChannelRelationQuery query, List<ChannelDTO> channels) {
        List<Long> channelIdList = CollUtil.map(channels, ChannelDTO::getId, true);
        if (CollUtil.isEmpty(channelIdList)) {
            return Collections.emptyMap();
        }
        MarketUserReq req = new MarketUserReq();
        req.setMarketId(query.getMarketId());
        req.setBindType(query.getBindType());
        req.setUserIds(channelIdList);
        return marketDomain.queryMarketUser(req).stream()
                .collect(Collectors.toMap(MarketUserVO::getClientId, Function.identity(), (exist, replace) -> exist));
    }

    /**
     * 组装单条关联关系
     *
     * @param channel 渠道商
     * @param bind    绑定行, 未绑定为 null
     * @return 关联关系
     */
    private MarketChannelRelationVO toRelationVO(ChannelDTO channel, MarketUserVO bind) {
        MarketChannelRelationVO vo = new MarketChannelRelationVO();
        vo.setChannelId(channel.getId());
        vo.setChannelName(channel.getName());
        if (StrUtil.isNotBlank(channel.getHeadImg())) {
            vo.setHeadImg(channel.getHeadImg());
        }
        vo.setBound(bind != null);
        if (bind != null) {
            vo.setBindId(bind.getId());
            vo.setBindTime(bind.getBindTime());
        }
        return vo;
    }

}
