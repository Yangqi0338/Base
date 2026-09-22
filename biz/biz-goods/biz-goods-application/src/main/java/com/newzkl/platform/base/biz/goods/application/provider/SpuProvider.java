package com.newzkl.platform.base.biz.goods.application.provider;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SkuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuSaleAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.*;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Function;

@Slf4j
@Service
public class SpuProvider implements ISpuFacade {

    @Autowired
    private SpuDomain spuDomain;

    @Override
    public List<ApiSkuVO> skuVOList(SkuQuery skuQuery) {
        com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery transfer = TransferUtils.transfer(skuQuery, com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery.class);
        transfer.resetQueryList();
        List<SkuVO> skuVOList = spuDomain.skuVOList(transfer);
        return TransferUtils.transfers(skuVOList, new Function<SkuVO, ApiSkuVO>() {
            @Override
            public ApiSkuVO apply(SkuVO skuVO) {
                return skuVO2SkuApiVO(skuVO);
            }
        });
    }

    @Override
    public List<ApiSpuVO> spu(SpuQuery spuQuery) {
        spuQuery.resetQueryList();
        List<SpuVO> spuVOList = spuDomain.querySpuPage(spuQuery).getRecords();
        return TransferUtils.transfers(spuVOList, this::spuVO2SpuApiVO);
    }

    @Override
    public List<ApiSpuVO> spuListByIds(List<Long> spuIdList) {
        if (CollUtil.isEmpty(spuIdList)) {
            return List.of();
        }
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setIdList(spuIdList);
        spuQuery.resetQueryList();
        // 走 listSelect: 不触碰登录身份, 供 MQ/定时任务等无登录态调用方取数
        return TransferUtils.transfers(spuDomain.listSelect(spuQuery), this::spuVO2SpuApiVO);
    }

    private ApiSpuVO spuVO2SpuApiVO(SpuVO spuVO) {
        ApiSpuVO apiSpuVO = new ApiSpuVO();
        apiSpuVO.setId(spuVO.getId());
        apiSpuVO.setState(spuVO.getState());
        apiSpuVO.setAccountId(spuVO.getAccountId());
        apiSpuVO.setCode(spuVO.getCode());
        apiSpuVO.setName(spuVO.getName());
        apiSpuVO.setTitle(spuVO.getTitle());
        apiSpuVO.setScrollImg(spuVO.getScrollImg());
        apiSpuVO.setImg(spuVO.getImg());
        apiSpuVO.setVideo(spuVO.getVideo());
        apiSpuVO.setDetail(spuVO.getDetail());
        apiSpuVO.setGoodsType(spuVO.getGoodsType());
        apiSpuVO.setCategoryId(spuVO.getCategoryId());
        apiSpuVO.setCategoryName(spuVO.getExpand().getCategoryName());
        apiSpuVO.setBrandId(spuVO.getBrandId());
        apiSpuVO.setBrandName(spuVO.getExpand().getBrandName());
        apiSpuVO.setFreePost(spuVO.getFreePost());
        apiSpuVO.setUnitPrice(spuVO.getUnitPrice());
        apiSpuVO.setDiscountRate(spuVO.getDiscountRate());
        apiSpuVO.setChannelType(spuVO.getChannelType());
        // 价格区间: 审核通过时按 SKU 价格聚合写入 expand, 此处原样透出
        apiSpuVO.setSupplierPriceBegan(spuVO.getExpand().getSupplierPriceBegan());
        apiSpuVO.setSupplierPriceEnd(spuVO.getExpand().getSupplierPriceEnd());
        apiSpuVO.setSalePriceBegan(spuVO.getExpand().getSalePriceBegan());
        apiSpuVO.setSalePriceEnd(spuVO.getExpand().getSalePriceEnd());
        apiSpuVO.setSalePrice(spuVO.getSalePrice());
        apiSpuVO.setSaleNum(spuVO.getSaleNum());
        apiSpuVO.setGoodsInfo(TransferUtils.transfer(spuVO.getGoodsInfo(),ApiSpuVO.MarketGoodsInfoVO::new));
        apiSpuVO.setFreightTemplateId(spuVO.getFreightTemplateId());
        apiSpuVO.setFreightTemplateName(spuVO.getFreightTemplateName());
        apiSpuVO.setDeliverTimeType(spuVO.getDeliverTimeType());
        apiSpuVO.setMaxDeliverDay(spuVO.getMaxDeliverDay());
        apiSpuVO.setVirtualSaleNum(spuVO.getVirtualSaleNum());
        apiSpuVO.setSaleAttributeList(TransferUtils.transfers(spuVO.getSpuSaleAttributeList(), spuAttributeVO -> {
            ApiSpuAttributeVO apiSpuAttributeVO = new ApiSpuAttributeVO();
            apiSpuAttributeVO.setName(spuAttributeVO.getName());
            apiSpuAttributeVO.setValue(spuAttributeVO.getValue());
            return apiSpuAttributeVO;
        }));
        apiSpuVO.setParamAttributeList(TransferUtils.transfers(spuVO.getSpuParamAttributeList(), spuAttributeVO -> {
            ApiSpuAttributeVO apiSpuAttributeVO = new ApiSpuAttributeVO();
            apiSpuAttributeVO.setName(spuAttributeVO.getName());
            apiSpuAttributeVO.setValue(spuAttributeVO.getValue());
            return apiSpuAttributeVO;
        }));
        apiSpuVO.setSaleState(CommonEnum.YesOrNo.getByBool(SpuEnum.State.SALE == spuVO.getState()));
        return apiSpuVO;
    }

    private ApiSkuVO skuVO2SkuApiVO(SkuVO skuVO) {
        ApiSkuVO apiSkuVO = new ApiSkuVO();
        apiSkuVO.setId(skuVO.getId());
        apiSkuVO.setImg(skuVO.getImg());
        apiSkuVO.setName(skuVO.getName());
        apiSkuVO.setSaleAttribute(TransferUtils.transfers(skuVO.getSaleAttribute(), skuSaleAttributeVO -> {
            ApiSkuSaleAttributeVO apiSkuSaleAttributeVO = new ApiSkuSaleAttributeVO();
            apiSkuSaleAttributeVO.setName(skuSaleAttributeVO.getName());
            apiSkuSaleAttributeVO.setValue(skuSaleAttributeVO.getValue());
            return apiSkuSaleAttributeVO;
        }));
        apiSkuVO.setSpuId(skuVO.getSpuId());
        apiSkuVO.setMarketPrice(skuVO.getMarketPrice());
        apiSkuVO.setSalePrice(skuVO.getSalePrice());
        apiSkuVO.setBuyStartQty(skuVO.getBuyStartQty());
        apiSkuVO.setSupplyPrice(skuVO.getSupplyPrice());
        apiSkuVO.setUnitPrice(skuVO.getUnitPrice());
        return apiSkuVO;
    }
}