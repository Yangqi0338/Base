package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.VirtualPackageDO;
import com.newzkl.platform.base.biz.goods.model.goods.query.virtual.VirtualPackageQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 通用套餐表Mapper接口
 */
@Mapper
public interface VirtualPackageDAO extends BaseMapper<VirtualPackageDO> {

    /**
     * 构建通用套餐查询条件
     *
     * <p>平台分页与三方可售列表共用: 类型/状态/关键字条件一致; 传入身份时按可售身份过滤,
     * 排序统一为排序值升序、主键倒序兜底</p>
     *
     * @param req 查询入参
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<VirtualPackageDO> getLw(VirtualPackageQuery req) {
        BaseLambdaQueryWrapper<VirtualPackageDO> wrapper = new BaseLambdaQueryWrapper<>(VirtualPackageDO.class);
        wrapper.eq(req.getPackageType() != null, VirtualPackageDO::getPackageType, req.getPackageType());
        wrapper.eq(req.getState() != null, VirtualPackageDO::getState, req.getState());
        if (req.getIdentity() != null) {
            wrapper.apply("FIND_IN_SET({0}, sale_scope)", req.getIdentity().getCodeStr());
        }
        if (StrUtil.isNotBlank(req.getSearchContent())) {
            wrapper.and(w -> w
                    .eq(VirtualPackageDO::getPackageCode, req.getSearchContent())
                    .or()
                    .like(VirtualPackageDO::getPackageName, req.getSearchContent())
            );
        }
        if (Boolean.TRUE.equals(req.getIdDesc())) {
            wrapper.orderByDesc(VirtualPackageDO::getId);
        } else {
            wrapper.orderByAsc(VirtualPackageDO::getSort);
            wrapper.orderByDesc(VirtualPackageDO::getId);
        }
        wrapper.orderBy(req);
        return wrapper;
    }
}
