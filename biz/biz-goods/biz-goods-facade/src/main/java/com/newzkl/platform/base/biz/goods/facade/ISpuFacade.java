package com.newzkl.platform.base.biz.goods.facade;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.facade.model.SkuQuery;
import com.newzkl.platform.base.common.ddd.facade.*;

import java.util.List;

/**
 * @author muc_fang
 * @Description: 市场
 * @date 2023/11/214:13
 */
public interface ISpuFacade {
    /**
     * SKU列表
     * @param skuQuery
     * @return
     */
    List<ApiSkuVO> skuVOList(SkuQuery skuQuery);

    List<ApiSpuVO> spu(SpuQuery spuQuery);

    Page<ApiSpuVO> spuPage(SpuQuery spuQuery);

    /**
     * 按 SPU 主键批量查询商品（系统级取数，供无登录态调用方使用）
     *
     * <p>出参与 {@link #spu(SpuQuery)} 同为 SPU 级契约, 但不含按当前登录身份装配的字段</p>
     *
     * @param spuIdList SPU 主键列表
     * @return 商品契约列表，无匹配返回空列表
     */
    List<ApiSpuVO> spuListByIds(List<Long> spuIdList);
}