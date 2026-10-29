package com.newzkl.platform.base.biz.content.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.content.infrastructure.entity.BannerDO;
import com.newzkl.platform.base.biz.content.model.banner.enums.BannerBizType;
import com.newzkl.platform.base.biz.content.model.banner.query.BannerPageQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

/**
 * 轮播图 DAO
 *
 * @author KC
 */
public interface BannerDAO extends BaseMapper<BannerDO> {

    /**
     * 构建轮播图查询条件
     *
     * <p>业务类型与启用状态为空时不追加条件; 结果按排序值升序、主键升序。</p>
     *
     * @param query 分页查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<BannerDO> getLw(BannerPageQuery query) {
        BaseLambdaQueryWrapper<BannerDO> wrapper = new BaseLambdaQueryWrapper<>(BannerDO.class);
        wrapper.notEmptyEq(BannerDO::getBizType, query.getBizType())
                .notEmptyEq(BannerDO::getIsEnabled, query.getIsEnabled());
        wrapper.orderByAsc(BannerDO::getSort).orderByAsc(BannerDO::getId);
        wrapper.orderBy(query);
        return wrapper;
    }

    /**
     * 构建已启用轮播图查询条件
     *
     * @param bizType   业务类型
     * @param excludeId 需排除的主键, 为空时不排除
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<BannerDO> getEnabledLw(BannerBizType bizType, Long excludeId) {
        BaseLambdaQueryWrapper<BannerDO> wrapper = new BaseLambdaQueryWrapper<>(BannerDO.class);
        wrapper.eq(BannerDO::getBizType, bizType)
                .eq(BannerDO::getIsEnabled, CommonEnum.YesOrNo.YES)
                .ne(excludeId != null, BannerDO::getId, excludeId);
        return wrapper;
    }
}
