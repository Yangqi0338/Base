package com.newzkl.platform.base.biz.market.domain.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;

import java.util.List;

/**
 * 商品出站端口（market 域调用 goods 域）
 *
 * @author KC
 */
public interface GoodsApi {

    /**
     * 查询单个 SPU
     */
    ApiSpuVO spu(Long goodsId);

    /**
     * 查询 SPU 下的 SKU 列表
     */
    List<ApiSkuVO> skuList(Long goodsId);

    /**
     * 批量查询 SPU
     */
    List<ApiSpuVO> spuList(List<Long> goodsIdList);

    /**
     * 按主键批量查询SPU, 不附加当前登录身份范围
     */
    List<ApiSpuVO> spuListByIds(List<Long> goodsIdList);

    /**
     * 按条件查询 SPU 列表（分页）
     *
     * @param spuQuery 查询条件（含分页、名称过滤等）
     * @return SPU 列表
     */
    List<ApiSpuVO> spuQuery(SpuQuery spuQuery);

    /**
     * 按条件查询 SPU 列表（分页）
     *
     * @param spuQuery 查询条件（含分页、名称过滤等）
     * @return SPU 列表
     */
    Page<ApiSpuVO> spuPage(SpuQuery spuQuery);

    /**
     * 批量查询 SKU
     */
    List<ApiSkuVO> skuListByIds(List<Long> skuIdList);
}
