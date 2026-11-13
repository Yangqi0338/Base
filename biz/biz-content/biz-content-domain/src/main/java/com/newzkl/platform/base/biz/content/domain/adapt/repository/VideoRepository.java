package com.newzkl.platform.base.biz.content.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.RecommendGroupEnum;
import com.newzkl.platform.base.biz.content.model.entity.VideoDTO;
import com.newzkl.platform.base.biz.content.model.query.VideoQuery;
import com.newzkl.platform.base.biz.content.model.req.VideoReq;
import com.newzkl.platform.base.biz.content.model.res.VideoRes;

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
    void save(VideoReq req);

    /**
     * 按主键删除视频
     *
     * @param id 主键ID
     */
    void deleteById(Long id);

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
     * <p>供推荐聚合使用, 返回领域实体供上层随机重排。</p>
     *
     * @param query 列表查询条件
     * @return 视频领域实体列表
     */
    List<VideoDTO> getVideoList(VideoQuery query);

    /**
     * 查询视频出参列表(按当前登录角色施加可见性)
     *
     * <p>C端角色(MEMBER)仅可见 {@code isVisible=1}。</p>
     *
     * @param query 列表查询条件
     * @return 视频出参列表
     */
    List<VideoRes> listVideoResForMember(VideoQuery query);

    /**
     * 按主键查询视频(无可见性校验)
     *
     * <p>供更新/删除前取旧值。</p>
     *
     * @param id 主键ID
     * @return 视频领域实体
     */
    VideoDTO getById(Long id);

    /**
     * 按主键查询视频(按当前登录角色施加可见性校验)
     *
     * <p>C端角色(MEMBER)访问不可见视频抛异常。</p>
     *
     * @param id 主键ID
     * @return 视频领域实体
     */
    VideoDTO getVideoByIdForView(Long id);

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

    /**
     * 用户发布视频列表
     *
     * @param query 分页查询条件
     * @return 视频出参列表
     */
    List<VideoRes> userIssueVideoList(VideoQuery query);

    /**
     * 按商品ID查询商品视频
     *
     * @param goodsId 门店商品记录ID（storeGoodsId）
     * @return 商品视频领域实体，未找到返回 null
     */
    VideoDTO findByGoodsId(Long goodsId);

    /**
     * 保存视频并返回主键
     *
     * @param video 视频领域实体
     * @return 保存后的视频实体（含生成的主键）
     */
    VideoDTO saveAndReturn(VideoDTO video);
}
