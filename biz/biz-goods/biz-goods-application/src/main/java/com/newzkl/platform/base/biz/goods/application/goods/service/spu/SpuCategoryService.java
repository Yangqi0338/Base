package com.newzkl.platform.base.biz.goods.application.goods.service.spu;


import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import java.util.List;

/**
 * @author muc_fang
 * @date 2023/11/317:50
 */
public interface SpuCategoryService {

    /**
     * 绑定品牌
     *
     * @param categoryId
     * @param brandId
     * @param isBind
     */
    void bindBrand(Long categoryId, Long brandId, boolean isBind);

    /**
     * Category分页
     */
    List<SpuCategoryVO> categoryList(SpuCategoryQuery categoryQuery);

}
