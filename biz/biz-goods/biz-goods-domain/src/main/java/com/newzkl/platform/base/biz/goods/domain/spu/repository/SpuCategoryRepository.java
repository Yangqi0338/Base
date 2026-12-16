package com.newzkl.platform.base.biz.goods.domain.spu.repository;

import com.newzkl.platform.base.biz.goods.domain.support.CategoryRepository;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;

import java.util.List;
import java.util.Set;

/**
 * 分类
 *
 * @author fang
 */
public interface SpuCategoryRepository extends CategoryRepository<SpuCategoryVO, SpuCategoryQuery> {

    /**
     * 查询分类及其全部下级分类主键
     *
     * <p>按分类祖先路径前缀匹配, 结果含传入分类自身</p>
     *
     * @param categoryId 分类主键, 为空返回空列表
     * @return 分类主键列表
     */
    List<Long> categoryIdListWithDescendants(Long categoryId);

    List<SpuCategoryVO> listByIdsOrCreatorId(Set<Long> ids, Long creatorId);

    boolean insert(SpuCategoryVO category);

    boolean updateById(SpuCategoryVO category);
}
