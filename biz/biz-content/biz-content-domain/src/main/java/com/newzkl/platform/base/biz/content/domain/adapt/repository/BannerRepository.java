package com.newzkl.platform.base.biz.content.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.model.banner.entity.BannerDTO;
import com.newzkl.platform.base.biz.content.model.banner.enums.BannerBizType;
import com.newzkl.platform.base.biz.content.model.banner.query.BannerPageQuery;

import java.util.List;

/**
 * 轮播图仓储接口
 *
 * @author KC
 */
public interface BannerRepository {

    /**
     * 保存轮播图
     *
     * @param banner 轮播图实体
     * @return 轮播图主键
     */
    Long save(BannerDTO banner);

    /**
     * 按主键更新轮播图
     *
     * @param banner 轮播图实体(含主键)
     */
    void update(BannerDTO banner);

    /**
     * 按主键删除轮播图
     *
     * @param id 主键ID
     */
    void deleteById(Long id);

    /**
     * 按主键查询轮播图
     *
     * @param id 主键ID
     * @return 轮播图实体, 不存在返回 null
     */
    BannerDTO getById(Long id);

    /**
     * 分页查询轮播图
     *
     * @param query 分页查询条件
     * @return 轮播图分页
     */
    Page<BannerDTO> page(BannerPageQuery query);

    /**
     * 查询指定业务类型下已启用的轮播图
     *
     * @param bizType 业务类型
     * @param limit   最大返回条数
     * @return 已启用轮播图列表, 按排序值升序
     */
    List<BannerDTO> listEnabled(BannerBizType bizType, int limit);

    /**
     * 统计指定业务类型下已启用的轮播图数量
     *
     * @param bizType   业务类型
     * @param excludeId 需排除的主键, 为空时不排除
     * @return 已启用数量
     */
    int countEnabled(BannerBizType bizType, Long excludeId);
}
