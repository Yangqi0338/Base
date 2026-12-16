package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuCategoryRepository;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuCategoryDO;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuCategoryDAO;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import com.newzkl.platform.base.biz.goods.infrastructure.support.AbstractLayerCategoryRepository;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

/**
 * 分类
 *
 * @author fang
 */
@Repository
@RequiredArgsConstructor
public class SpuCategoryRepositoryImpl
        extends AbstractLayerCategoryRepository<SpuCategoryDO, SpuCategoryVO, SpuCategoryQuery>
        implements SpuCategoryRepository {

    private final SpuCategoryDAO categoryDAO;

    @Override
    protected BaseMapper<SpuCategoryDO> getMapper() {
        return categoryDAO;
    }

    @Override
    protected BaseLambdaQueryWrapper<SpuCategoryDO> getLw(SpuCategoryQuery query) {
        return categoryDAO.getLw(query);
    }

    @Override
    protected Class<SpuCategoryDO> getEntityClass() {
        return SpuCategoryDO.class;
    }

    @Override
    protected Class<SpuCategoryVO> getVoClass() {
        return SpuCategoryVO.class;
    }

    @Override
    public List<Long> categoryIdListWithDescendants(Long categoryId) {
        if (categoryId == null) {
            return List.of();
        }
        SpuCategoryDO category = categoryDAO.selectById(categoryId);
        if (category == null) {
            return List.of();
        }
        // 祖先链不含自身: 后代以 "父链+自身id," 开头, 自身需单独并入
        String subtreePath = StrUtil.blankToDefault(category.getPidList(), "") + categoryId + ",";
        BaseLambdaQueryWrapper<SpuCategoryDO> wrapper = new BaseLambdaQueryWrapper<>();
        wrapper.and(w -> w.eq(SpuCategoryDO::getId, categoryId)
                .or()
                .likeRight(SpuCategoryDO::getPidList, subtreePath));
        return categoryDAO.selectList(wrapper).stream()
                .map(SpuCategoryDO::getId)
                .toList();
    }

    @Override
    public List<SpuCategoryVO> listByIdsOrCreatorId(Set<Long> ids, Long creatorId) {
        return categoryDAO.selectList(Wrappers.<SpuCategoryDO>lambdaQuery()
                        .eq(SpuCategoryDO::getCreatorId, creatorId)
                        .or(ids != null && !ids.isEmpty(), query -> query.in(SpuCategoryDO::getId, ids)))
                .stream().map(row -> TransferUtils.transfer(row, SpuCategoryVO.class)).toList();
    }

    @Override
    public boolean insert(SpuCategoryVO category) {
        return categoryDAO.insert(TransferUtils.transfer(category, SpuCategoryDO.class)) == 1;
    }

    @Override
    public boolean updateById(SpuCategoryVO category) {
        return categoryDAO.updateById(TransferUtils.transfer(category, SpuCategoryDO.class)) == 1;
    }
}
