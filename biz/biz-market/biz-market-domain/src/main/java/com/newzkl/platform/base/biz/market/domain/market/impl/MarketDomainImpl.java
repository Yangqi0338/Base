package com.newzkl.platform.base.biz.market.domain.market.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.MarketRepository;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketBindDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
import com.newzkl.platform.base.biz.market.model.query.market.AppBindMarketGoodsPageQuery;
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
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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
    public Page<BindMarketGoodsRes> queryMarketGoods(AppBindMarketGoodsPageQuery query) {
        return marketRepository.queryMarketGoods(query);
    }

    @Override
    public Page<MarketRes> queryMarketList(MarketQuery query) {
        Page<MarketRes> page = marketRepository.queryMarketList(query);
        fillSales(page.getRecords());
        return page;
    }

    /**
     * 回填市场销量与销售额
     *
     * <p>销量事实由外部能力模块承载, 本域按"本页市场"一次批量取数: 未装配实现或取数异常时保持原值(不伪装成 0),
     * 只有确实无成交才落 0</p>
     *
     * @param records 当前页市场
     */
    private void fillSales(List<MarketRes> records) {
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
            record.setSellNum(summary == null || summary.getSalesCount() == null ? 0 : summary.getSalesCount());
            record.setSellAmount(Money.of(summary == null || summary.getSalesAmount() == null
                    ? BigDecimal.ZERO : summary.getSalesAmount()));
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
     *
     * <p>解绑为删行, 绑定记录存在即绑定中, 重复绑定只更新不重复累加;
     * 仅供 {@link #appChannelBindMarket} 内部复用, 事务由外层方法保证</p>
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
        if (bind == null) {
            throw new PlatformException(BaseErrorCode.NODATA, "市场绑定");
        }
        if (!Objects.equals(bind.getUserId(), operatorId)) {
            throw new PlatformException(BaseErrorCode.NO_AUTH);
        }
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
    public List<MarketRpcVO> queryAccountBindMarket(Long accountId) {
        BindMarketListReq req = new BindMarketListReq();
        req.setBindAccountId(accountId);
        List<BindMarketVO> list = queryBindMarket(req);
        return TransferUtils.transfers(list, MarketRpcVO.class);
    }

}
