package com.newzkl.platform.base.biz.goods.domain.virtual.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.goods.entity.VirtualPackageDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.virtual.VirtualPackageQuery;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PackageEnum;

import java.util.List;

/**
 * 通用套餐仓储
 */
public interface VirtualPackageRepository {

    /**
     * 新增套餐
     *
     * @param packageDTO 套餐数据
     */
    void create(VirtualPackageDTO packageDTO);

    /**
     * 更新套餐
     *
     * @param packageDTO 套餐数据
     */
    void update(VirtualPackageDTO packageDTO);

    /**
     * 按主键查询
     *
     * @param id 套餐ID
     * @return 套餐数据, 不存在返回 null
     */
    VirtualPackageDTO detail(Long id);

    /**
     * 分页查询
     *
     * @param req 查询入参
     * @return 套餐分页
     */
    Page<VirtualPackageDTO> page(VirtualPackageQuery req);

    /**
     * 列表查询
     *
     * @param req 查询入参
     * @return 套餐列表
     */
    List<VirtualPackageDTO> list(VirtualPackageQuery req);

    /**
     * 统计同类型同名称套餐数量
     *
     * @param packageType 套餐类型
     * @param packageName 套餐名称
     * @param excludeId   排除的套餐ID, 可为空
     * @return 命中数量
     */
    long countByTypeAndName(PackageEnum.Type packageType, String packageName, Long excludeId);
}
