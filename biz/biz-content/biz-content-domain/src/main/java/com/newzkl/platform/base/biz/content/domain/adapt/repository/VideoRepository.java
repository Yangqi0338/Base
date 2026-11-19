package com.newzkl.platform.base.biz.content.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.model.entity.VideoDTO;
import com.newzkl.platform.base.biz.content.model.query.VideoQuery;
import com.newzkl.platform.base.biz.content.model.req.VideoReq;
import com.newzkl.platform.base.biz.content.model.res.VideoRes;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.RecommendGroupEnum;

import java.util.List;

/**
 * 视频仓储接口
 *
 * @author KC
 */
public interface VideoRepository {

    /**
     * 保存视频
     *
     * @param req 视频入参
     */
    VideoDTO save(VideoReq req);

    /**
     * 按主键删除视频
     *
     * @param id 主键ID
     */
    void deleteById(Long id);

    /**
     * 按条件更新视频关联状态
     *
     * @param query 更新范围
     * @param state 目标状态
     * @return 实际更新行数
     */
    int updateState(VideoQuery query, VideoEnum.State state);

    /**
     * 统计视频数量
     *
     * @param query 查询条件
     * @return 视频数量
     */
    int count(VideoQuery query);

    /**
     * 按主键更新视频
     *
     * @param req 视频入参(含主键ID)
     */
    void update(VideoReq req);

    /**
     * 分页查询视频
     *
     * @param query 分页查询条件
     * @return 分页结果(未填分类名/发布人/互动数)
     */
    Page<VideoRes> getVideoPage(VideoQuery query);

    /**
     * 查询视频领域实体列表
     *
     * @param query 列表查询条件
     * @return 视频领域实体列表
     */
    List<VideoDTO> getVideoList(VideoQuery query);

    /**
     * 按主键查询视频(无可见性校验)
     *
     * @param query 列表查询条件
     * @return 视频领域实体
     */
    VideoDTO detail(VideoQuery query);

    /**
     * 取当前登录角色对应的推荐人群集合
     *
     * @return 推荐人群名称集合
     */
    List<RecommendGroupEnum> currentRecommendGroups();

    /**
     * 点赞视频列表
     *
     * @param query 分页查询条件
     * @return 视频出参列表
     */
    List<VideoRes> likeVideoList(VideoQuery query);
}
