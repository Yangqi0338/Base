package com.newzkl.platform.base.biz.content.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.content.infrastructure.entity.VideoCategoryDO;
import com.newzkl.platform.base.biz.content.model.videocategory.query.VideoCategoryPageQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 视频分类 DAO
 *
 * <p>迁移自旧 {@code com.zkl.scm.admin.infrastructure.dao.VideoCategoryDAO}。
 * 旧 {@code VideoCategoryDAO.xml} 为空 mapper(无自定义 SQL), 故不迁 XML。
 * 类名加 {@code Content} 域前缀以规避跨域 mapper bean 重名。</p>
 *
 * @author KC
 */
@Mapper
@Repository
public interface VideoCategoryDAO extends BaseMapper<VideoCategoryDO> {

    /**
     * 构建视频分类查询条件
     *
     * <p>原 {@code getLwByPage}、{@code getLwById}、{@code getLwByIdList}、
     * {@code getLwByRecommendGroups} 与 {@code getLwByEnabled} 的条件已并入
     * {@link VideoCategoryPageQuery}: 分类名称、推荐人群、主键、主键集合、启用状态为空时不追加条件;
     * 排序值升序、创建时间倒序由 {@link VideoCategoryPageQuery#getOrderBySortAndCreateTime()}
     * 显式开启, 更新定位、按集合查询与权重查询维持原无排序语义。</p>
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<VideoCategoryDO> getLw(VideoCategoryPageQuery query) {
        BaseLambdaQueryWrapper<VideoCategoryDO> wrapper = new BaseLambdaQueryWrapper<>(VideoCategoryDO.class);
        wrapper.notEmptyIn(VideoCategoryDO::getId, query.getIdList());
        wrapper.notEmptyEq(VideoCategoryDO::getId, query.getId());
        wrapper.notEmptyLike(VideoCategoryDO::getName, query.getName());
        wrapper.likeList(VideoCategoryDO::getRecommendGroups, query.getRecommendGroups());
        wrapper.eq(query.getIsEnabled() != null, VideoCategoryDO::getIsEnabled, query.getIsEnabled());
        if (Boolean.TRUE.equals(query.getOrderBySortAndCreateTime())) {
            wrapper.orderByAsc(VideoCategoryDO::getSort);
            wrapper.orderByDesc(VideoCategoryDO::getCreateTime);
        }
        return wrapper;
    }
}
