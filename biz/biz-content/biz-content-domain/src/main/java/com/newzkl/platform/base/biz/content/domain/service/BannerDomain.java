package com.newzkl.platform.base.biz.content.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.model.banner.enums.BannerBizType;
import com.newzkl.platform.base.biz.content.model.banner.query.BannerPageQuery;
import com.newzkl.platform.base.biz.content.model.banner.req.BannerReq;
import com.newzkl.platform.base.biz.content.model.banner.res.BannerRes;

import java.util.List;

/**
 * 轮播图领域服务
 *
 * @author KC
 */
public interface BannerDomain {

    /**
     * 新增轮播图
     *
     * @param req             轮播图入参
     * @param maxEnabledCount 该业务类型启用数量上限
     */
    void createBanner(BannerReq req, int maxEnabledCount);

    /**
     * 修改轮播图
     *
     * @param req             轮播图入参(含主键ID)
     * @param maxEnabledCount 该业务类型启用数量上限
     */
    void updateBanner(BannerReq req, int maxEnabledCount);

    /**
     * 删除轮播图
     *
     * @param id 主键ID
     */
    void deleteBanner(Long id);

    /**
     * 按主键查询轮播图
     *
     * @param id 主键ID
     * @return 轮播图出参
     */
    BannerRes getBanner(Long id);

    /**
     * 分页查询轮播图
     *
     * @param query 分页查询条件
     * @return 轮播图分页
     */
    Page<BannerRes> getBannerPage(BannerPageQuery query);

    /**
     * 查询指定业务类型下已启用的轮播图
     *
     * @param bizType 业务类型
     * @param limit   最大返回条数
     * @return 已启用轮播图列表
     */
    List<BannerRes> listEnabled(BannerBizType bizType, int limit);
}
