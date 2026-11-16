package com.newzkl.platform.base.biz.goods.application.provider;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.FreightTemplateApi;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.*;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SkuStockDeductCommand;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.*;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 商品 facade 的本域实现
 *
 * <p>负责内部视图到对外契约的转换, 查询统一委托 {@code SpuDomain}</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpuProvider implements ISpuFacade {

    private final SpuDomain spuDomain;
    private final FreightTemplateApi freightTemplateApi;

    @Override
    public List<ApiSkuVO> skuVOList(SkuQuery skuQuery) {
        // facade 自有 query 与内部 rpc query 物理隔离, 先转内部模型再查
        com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery transfer = TransferUtils.transfer(skuQuery, com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery.class);
        transfer.resetQueryList();
        List<SkuVO> skuVOList = spuDomain.skuVOList(transfer);
        return TransferUtils.transfers(skuVOList, this::skuVO2SkuApiVO);
    }

    @Override
    public ApiSpuVO spu(Long id) {
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setId(id);
        SpuVO spuVO = spuDomain.voByQuery(spuQuery);

        Long freightTemplateId = spuVO.getFreightTemplateId();
        if (freightTemplateId != null) {
            Map<Long, FreightTemplateInfo> templateMap = freightTemplateApi.mapByIds(List.of(freightTemplateId));
            spuVO.setFreightTemplate(templateMap.get(freightTemplateId));
        }

        return TransferUtils.transfer(spuVO, this::spuVO2SpuApiVO);
    }

    @Override
    public Page<ApiSpuVO> spuPage(SpuRpcQuery spuQuery) {
        SpuQuery query = TransferUtils.transfer(spuQuery, SpuQuery.class);
        Page<SpuVO> spuVOList = spuDomain.querySpuPage(query);
        return TransferUtils.transferPage(spuVOList, this::spuVO2SpuApiVO);
    }

    @Override
    public long countSpu(SpuRpcQuery spuQuery) {
        SpuQuery query = TransferUtils.transfer(spuQuery, SpuQuery.class);
        return spuDomain.countSpu(query);
    }

    @Override
    public List<Long> pageSuccAuditSpuIds(SpuCursorRpcQuery query) {
        return spuDomain.pageSuccAuditSpuIds(query.getLastSpuId(), query.getSize());
    }

    @Override
    public List<Long> categoryIdListWithDescendants(CategoryIdRpcQuery query) {
        List<Long> result = new ArrayList<>();

        for (Long categoryId : query.getCategoryIdList()) {
            List<Long> longs = spuDomain.categoryIdListWithDescendants(categoryId);
            if (CollUtil.isNotEmpty(longs)) {
                result.add(categoryId);
                result.addAll(longs);
            }
        }
        return result;
    }

    private ApiSpuVO spuVO2SpuApiVO(SpuVO spuVO) {
        ApiSpuVO apiSpuVO = TransferUtils.transfer(spuVO.getExpand(), ApiSpuVO::new);
        TransferUtils.transfer(spuVO, apiSpuVO);
        apiSpuVO.setSaleState(CommonEnum.YesOrNo.getByBool(SpuEnum.State.SALE == spuVO.getState()));
        apiSpuVO.setSaleAttributeList(TransferUtils.transfers(spuVO.getSpuSaleAttributeList(), ApiSpuAttributeVO.class));
        apiSpuVO.setParamAttributeList(TransferUtils.transfers(spuVO.getSpuParamAttributeList(), ApiSpuAttributeVO.class));
        return apiSpuVO;
    }

    private ApiSkuVO skuVO2SkuApiVO(SkuVO skuVO) {
        ApiSkuVO apiSkuVO = TransferUtils.transfer(skuVO.getExpand(), ApiSkuVO::new);
        TransferUtils.transfer(skuVO, apiSkuVO);
        apiSkuVO.setWeight(skuVO.getWeight());
        apiSkuVO.setVolume(skuVO.getVolume());
        return apiSkuVO;
    }

    @Override
    public void deductStock(SkuStockDeductRpcReq req) {
        if (req == null || CollUtil.isEmpty(req.getItems())) {
            return;
        }
        List<SkuStockDeductCommand> commands = req.getItems().stream()
                .map(item -> new SkuStockDeductCommand(item.getSkuId(), item.getSpuId(), item.getQuantity()))
                .collect(java.util.stream.Collectors.toList());
        spuDomain.deductStock(commands, req.getOrderNo());
    }
}
