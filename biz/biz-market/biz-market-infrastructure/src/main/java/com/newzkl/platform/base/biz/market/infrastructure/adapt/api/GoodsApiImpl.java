package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SkuQuery;
import com.newzkl.platform.base.biz.goods.facade.model.SpuRpcQuery;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.model.query.relation.MarketGoodsQuery;
import com.newzkl.platform.base.biz.order.facade.FreightTemplateFacade;
import com.newzkl.platform.base.biz.order.facade.model.freight.FreightTemplateRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.freight.FreightTemplateRpcVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 商品出站端口实现（调用 biz-goods 域）
 *
 * @author KC
 */
@Slf4j
@Component
public class GoodsApiImpl implements GoodsApi {

    @RpcReference
    private ISpuFacade spuFacade;

    @RpcReference
    private FreightTemplateFacade freightTemplateFacade;

    @Override
    public ApiSpuVO spu(Long goodsId) {
        if (goodsId == null) {
            return null;
        }
        return spuFacade.spu(goodsId);
    }

    @Override
    public List<ApiSkuVO> skuList(Long goodsId) {
        if (goodsId == null) {
            return new ArrayList<>();
        }
        SkuQuery query = new SkuQuery();
        query.setSpuId(goodsId);
        return spuFacade.skuVOList(query);
    }

    @Override
    public List<ApiSpuVO> spuListByIds(List<Long> goodsIdList) {
        if (goodsIdList == null || goodsIdList.isEmpty()) {
            return new ArrayList<>();
        }
        SpuRpcQuery query = new SpuRpcQuery();
        query.setIdList(goodsIdList);
        query.resetQueryList();
        return  spuFacade.spuPage(query).getRecords();
    }

    @Override
    public Page<ApiSpuVO> spuSalePage(MarketGoodsQuery marketGoodsQuery) {
        if (marketGoodsQuery == null) {
            return new Page<>();
        }
        // 可销售的
        SpuRpcQuery spuRpcQuery = new SpuRpcQuery();
        spuRpcQuery.reset(marketGoodsQuery);
        spuRpcQuery.setIdList(marketGoodsQuery.getGoodIds());
        spuRpcQuery.setName(marketGoodsQuery.getGoodsName());
        spuRpcQuery.setState(SpuEnum.State.SALE);
        spuRpcQuery.setSalePriceStart(marketGoodsQuery.getSalePriceL());
        spuRpcQuery.setSalePriceEnd(marketGoodsQuery.getSalePriceR());
        spuRpcQuery.setCategoryId(marketGoodsQuery.getCategoryId());
        spuRpcQuery.setPlatformAuditFlag(marketGoodsQuery.getPlatformAuditFlag());
        // 未显式指定排序时按采购价倒序, 显式排序以请求为准
        spuRpcQuery.initSortField(SpuRpcQuery.SpuSortType.SALE_PRICE.getField(), true);
        return spuFacade.spuPage(spuRpcQuery);
    }

    @Override
    public java.util.Set<Long> platformAuditedSpuIds(List<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return java.util.Set.of();
        }
        SpuRpcQuery query = new SpuRpcQuery();
        query.setIdList(spuIds);
        query.setPlatformAuditFlag(CommonEnum.YesOrNo.YES);
        query.resetQueryList();
        return spuFacade.spuPage(query).getRecords().stream()
                .map(ApiSpuVO::getId)
                .collect(Collectors.toSet());
    }
    /**
     * 批量查询商品运费模板
     *
     * @param templateIds 运费模板 ID 列表
     * @return 按模板 ID 索引的运费模板
     */
    @Override
    public Map<Long, FreightTemplateInfo> freightTemplates(List<Long> templateIds) {
        if (templateIds.isEmpty()) {
            return Map.of();
        }
        return freightTemplateFacade.listByIds(FreightTemplateRpcQuery.of(templateIds)).stream()
                .collect(Collectors.toMap(FreightTemplateRpcVO::getId,
                        row -> TransferUtils.transfer(row, FreightTemplateInfo.class), (first, second) -> first));
    }
}
