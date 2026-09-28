package com.newzkl.platform.base.biz.market.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.market.application.service.MarketGoodsService;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.biz.market.model.req.market.UpdateMarketDataReq;
import com.newzkl.platform.base.biz.market.model.req.relation.SaveGoodsRelationReq;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 市场商品应用服务实现
 *
 * <p>编排下移自 {@code MarketGoodsController}: 商品关系落库与市场商品数累加、选品前置
 * 校验在此收敛, 保证跨领域操作在同一事务内。</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class MarketGoodsServiceImpl implements MarketGoodsService {

    private final GoodsRelationDomain goodsRelationDomain;
    private final MarketDomain marketDomain;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveMarketGoodsRelation(SaveGoodsRelationReq req) {
        req.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        // 只按本次真正加入成功的商品累加市场商品数: 关系已存在被去重的不计数
        List<Long> savedGoodsIds = goodsRelationDomain.saveGoodsRelation(req);
        if (CollUtil.isEmpty(savedGoodsIds)) {
            return;
        }
        marketDomain.alterMarketData(UpdateMarketDataReq.buildUpdateMarketDataReq(
                req.getMarketId(), MarketEnum.NumType.GOODS_NUM, savedGoodsIds.size()));
    }
}
