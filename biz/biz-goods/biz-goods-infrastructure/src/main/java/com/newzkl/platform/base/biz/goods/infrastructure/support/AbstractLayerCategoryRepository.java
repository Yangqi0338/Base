package com.newzkl.platform.base.biz.goods.infrastructure.support;

import com.newzkl.platform.base.biz.goods.infrastructure.support.CategoryLayerDO;
import com.newzkl.platform.base.biz.goods.model.biz.req.CategoryReq;
import com.newzkl.platform.base.biz.goods.model.biz.req.query.CategoryQuery;

/**
 * 层级分类 Repository 抽象基类
 * <p>
 * 在 categorySave 时自动计算 pidList 和 level（数据完整性推导）
 *
 * @param <T> DO 实体类型（extends CategoryLayerDO）
 * @param <V> VO 类型
 * @param <Q> 查询类型（extends CategoryQuery）
 * @author fang
 */
public abstract class AbstractLayerCategoryRepository<T extends CategoryLayerDO, V, Q extends CategoryQuery>
        extends AbstractCategoryRepository<T, V, Q> {

    @Override
    public void categorySave(CategoryReq categoryReq) {
        T categoryDO = com.newzkl.platform.base.common.core.utils.common.TransferUtils.transfer(categoryReq, getEntityClass());
        // 祖先链含虚拟根 0, 不含自身, 末尾逗号; 不依赖 insert 前的自身 id
        if (categoryReq.getPid() == null || categoryReq.getPid() == 0) {
            categoryDO.setPid(0L);
            categoryDO.setLevel(1);
            categoryDO.setPidList("0,");
        } else {
            T parent = getMapper().selectById(categoryReq.getPid());
            categoryDO.setLevel(parent.getLevel() + 1);
            categoryDO.setPidList(parent.getPidList() + parent.getId() + ",");
        }
        getMapper().insert(categoryDO);
    }

}
