package com.newzkl.platform.base.biz.store.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;

import java.util.List;

/** 商品出站端口。 */
public interface GoodsApi {

    ApiSpuVO spu(Long goodsId);

    List<ApiSkuVO> skuList(Long goodsId);

    List<ApiSpuVO> spuList(List<Long> goodsIds);

    List<ApiSkuVO> skuListBySpuIds(List<Long> goodsIds);

    /**
     * 查询商品分类及其全部下级分类主键
     *
     * @param categoryIdList 分类主键
     * @return 分类主键列表, 含自身, 无匹配返回空列表
     */
    List<Long> categoryIdListWithDescendants(List<Long> categoryIdList);

    /**
     * 按供应商账号ID列表查询商品主键列表
     *
     * @param accountIds 供应商账号ID列表
     * @return 商品ID列表, 无匹配返回空列表
     */
    List<Long> spuIdsByAccountIds(List<Long> accountIds);
}
