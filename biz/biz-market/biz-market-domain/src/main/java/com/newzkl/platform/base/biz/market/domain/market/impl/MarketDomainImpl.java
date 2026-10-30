package com.newzkl.platform.base.biz.market.domain.market.impl;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.MarketRepository;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketBindDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
import com.newzkl.platform.base.biz.market.model.query.market.AppBindMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.query.market.MarketQuery;
import com.newzkl.platform.base.biz.market.model.req.market.BindMarketListReq;
import com.newzkl.platform.base.biz.market.model.req.market.ClientBindMarketReq;
import com.newzkl.platform.base.biz.market.model.req.market.MarketUserReq;
import com.newzkl.platform.base.biz.market.model.req.market.UpdateMarketDataReq;
import com.newzkl.platform.base.biz.market.model.vo.market.*;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.GoodsSalesSummary;
import com.newzkl.platform.base.common.ddd.facade.MarketRpcVO;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class MarketDomainImpl implements MarketDomain {

    private final MarketRepository marketRepository;

    /** 商品销量提供方(公共反向扩展点): 未装配时跳过销量回填 */
    private final ObjectProvider<GoodsSalesProvider> goodsSalesProvider;

    @Override
    public Page<BindMarketGoodsRes> queryMarketGoods(AppBindMarketGoodsQuery query) {
        return marketRepository.queryMarketGoods(query);
    }

    @Override
    public Page<MarketRes> queryMarketList(MarketQuery query) {
        Page<MarketRes> page = marketRepository.queryMarketList(query);
        fillSellAmount(page.getRecords());
        return page;
    }

    /**
     * 回填市场销售额
     *
     * <p>销量读本地 {@code sell_num}, 不再由 BI 覆盖; 销售额事实仍由外部能力模块承载,
     * 未装配实现或取数异常时保持原值</p>
     *
     * @param records 当前页市场
     */
    private void fillSellAmount(List<MarketRes> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        GoodsSalesProvider provider = goodsSalesProvider.getIfAvailable();
        if (provider == null) {
            log.warn("[market][market] 商品销量提供方未装配, 跳过市场销量回填");
            return;
        }
        List<Long> marketIds = records.stream()
                .map(MarketRes::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(marketIds)) {
            return;
        }
        Map<Long, GoodsSalesSummary> summaryMap;
        try {
            summaryMap = provider.queryMarketGoodsSales(marketIds);
        } catch (Exception e) {
            log.error("[market][market] 市场销量取数失败, 保持原值: marketCount={}", marketIds.size(), e);
            return;
        }
        if (summaryMap == null) {
            return;
        }
        records.forEach(record -> {
            if (record.getId() == null) {
                return;
            }
            GoodsSalesSummary summary = summaryMap.get(record.getId());
            record.setSellAmount(summary == null || summary.getSalesAmount() == null
                    ? Money.ZERO : summary.getSalesAmount());
        });
    }

    @Override
    public MarketRes queryMarket(Long marketId) {
        return marketRepository.queryMarket(marketId);
    }

    @Override
    public void saveMarket(MarketDTO marketDTO) {
        marketRepository.saveMarket(marketDTO);
    }

    @Override
    public void updateMarket(MarketDTO marketDTO) {
        marketRepository.updateMarket(marketDTO);
    }

    /**
     * 渠道商绑定市场, 新建绑定关系时累加市场 sub_bind_num
     */
    private Long bindMarket(ClientBindMarketReq req) {
        MarketBindDTO exist = marketRepository.queryAccountIsBindMarket(req);
        MarketBindDTO marketBindDTO = TransferUtils.transfer(req, MarketBindDTO::new);
        marketBindDTO.setState(CommonEnum.YesOrNo.YES);
        if (exist == null) {
            marketBindDTO.setCreateTime(LocalDateTime.now());
            marketRepository.createMarketBind(marketBindDTO);
            marketRepository.alterMarketData(UpdateMarketDataReq.buildUpdateMarketDataReq(
                    req.getMarketId(), MarketEnum.NumType.SUB_BIND_NUM, 1));
        } else {
            marketBindDTO.setId(exist.getId());
            marketRepository.updateMarketBind(marketBindDTO);
        }
        return marketBindDTO.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long appChannelBindMarket(ClientBindMarketReq req) {
        req.setBindType(AccountEnum.Identity.CHANNEL);
        return this.bindMarket(req);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deBindMarket(Long id, Long operatorId) {
        MarketBindDTO bind = marketRepository.queryMarketBind(id);
        ThrowsException.isNull(bind, BaseErrorCode.NODATA, "市场绑定记录不存在");
        ThrowsException.isFalse(Objects.equals(bind.getUserId(), operatorId), BaseErrorCode.NO_AUTH);
        if (CommonEnum.YesOrNo.NO == bind.getState()) {
            return;
        }
        marketRepository.deBindMarket(id);
        marketRepository.alterMarketData(UpdateMarketDataReq.buildUpdateMarketDataReq(
                bind.getMarketId(), MarketEnum.NumType.SUB_BIND_NUM, -1));
    }

    @Override
    public List<BindMarketVO> queryBindMarket(BindMarketListReq req) {
        return marketRepository.queryBindMarket(req);
    }

    @Override
    public List<MarketUserVO> queryMarketUser(MarketUserReq req) {
        return marketRepository.queryMarketUser(req);
    }

    @Override
    public void alterMarketData(UpdateMarketDataReq req) {
        marketRepository.alterMarketData(req);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void increaseSellNum(List<SkuOrderMessageVO> skuOrderList) {
        if (CollUtil.isEmpty(skuOrderList)) {
            return;
        }
        // 先按 SPU 聚合, 避免同 SPU 多 SKU 行重复扇出
        Map<Long, Integer> spuDeltaMap = new HashMap<>();
        for (SkuOrderMessageVO item : skuOrderList) {
            if (item == null || item.getSpuId() == null || item.getCount() == null || item.getCount() <= 0) {
                continue;
            }
            spuDeltaMap.merge(item.getSpuId(), item.getCount(), Integer::sum);
        }
        if (spuDeltaMap.isEmpty()) {
            return;
        }
        Map<Long, List<Long>> marketIdsBySpu = marketRepository.marketIdsBySpuIds(spuDeltaMap.keySet());
        if (CollUtil.isEmpty(marketIdsBySpu)) {
            return;
        }
        Map<Long, Integer> marketDeltaMap = new HashMap<>();
        spuDeltaMap.forEach((spuId, delta) -> {
            List<Long> marketIds = marketIdsBySpu.get(spuId);
            if (CollUtil.isEmpty(marketIds)) {
                return;
            }
            marketIds.stream()
                    .filter(Objects::nonNull)
                    .distinct()
                    .forEach(marketId -> marketDeltaMap.merge(marketId, delta, Integer::sum));
        });
        marketDeltaMap.forEach((marketId, delta) -> marketRepository.alterMarketData(
                UpdateMarketDataReq.buildUpdateMarketDataReq(marketId, MarketEnum.NumType.SELL_NUM, delta)));
        int quantityTotal = spuDeltaMap.values().stream().mapToInt(Integer::intValue).sum();
        log.info("[market][sell-num] 市场销量累加完成 skuOrderLineCount={} quantityTotal={} spuCount={} marketCount={}",
                skuOrderList.size(), quantityTotal, spuDeltaMap.size(), marketDeltaMap.size());
    }

    @Override
    public List<MarketRpcVO> queryAccountBindMarket(Long accountId) {
        BindMarketListReq req = new BindMarketListReq();
        req.setBindAccountId(accountId);
        List<BindMarketVO> list = queryBindMarket(req);
        return TransferUtils.transfers(list, MarketRpcVO.class);
    }

}
