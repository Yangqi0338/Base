package com.newzkl.platform.base.biz.goods.application.provider;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SkuQuery;
import com.newzkl.platform.base.biz.goods.facade.model.SpuCursorRpcQuery;
import com.newzkl.platform.base.biz.goods.facade.model.SpuIdRpcQuery;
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

/**
 * 商品 facade 的本域实现
 *
 * <p>负责内部视图到对外契约的转换, 查询统一委托 {@code SpuDomain}</p>
 *
 * @author KC
 */
@Slf4j
@Service
public class SpuProvider implements ISpuFacade {

    @Autowired
    private SpuDomain spuDomain;

    @Override
    public List<ApiSkuVO> skuVOList(SkuQuery skuQuery) {
        // facade 自有 query 与内部 rpc query 物理隔离, 先转内部模型再查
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
    public Page<ApiSpuVO> spuPage(SpuQuery spuQuery) {
        Page<SpuVO> spuVOList = spuDomain.querySpuPage(spuQuery);
        return TransferUtils.transferPage(spuVOList, this::spuVO2SpuApiVO);
    }

    @Override
    public long countSpu(SpuQuery spuQuery) {
        return spuDomain.countSpu(spuQuery);
    }

    @Override
    public List<ApiSpuVO> spuListByIds(SpuIdRpcQuery query) {
        List<Long> spuIdList = query.getSpuIdList();
        if (CollUtil.isEmpty(spuIdList)) {
            return List.of();
        }
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setIdList(spuIdList);
        spuQuery.resetQueryList();
        // 走 listSelect: 不触碰登录身份, 供 MQ/定时任务等无登录态调用方取数
        return TransferUtils.transfers(spuDomain.listSelect(spuQuery), this::spuVO2SpuApiVO);
    }

    @Override
    public List<Long> pageSuccAuditSpuIds(SpuCursorRpcQuery query) {
        return spuDomain.pageSuccAuditSpuIds(query.getLastSpuId(), query.getSize());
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
        return apiSkuVO;
    }
}
