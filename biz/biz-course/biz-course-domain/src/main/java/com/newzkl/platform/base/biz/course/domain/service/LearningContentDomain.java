package com.newzkl.platform.base.biz.course.domain.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningCollectQuery;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningContentQuery;
import com.newzkl.platform.base.biz.course.model.learning.req.LearningContentReq;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningContentRes;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningRecentRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;

import java.util.List;

/**
 * 学习内容领域服务, 身份取当前登录人
 *
 * @author noah
 */
public interface LearningContentDomain {

    /**
     * 新增内容, 同时创建占位章节
     */
    LearningContentRes addContent(LearningContentReq req);

    /**
     * 编辑内容, 同步占位章节
     */
    LearningContentRes editContent(LearningContentReq req);

    /**
     * 按主键查内容
     */
    LearningContentRes getContentById(Long id);

    /**
     * 分页查内容
     */
    IPage<LearningContentRes> pageContent(LearningContentQuery query);

    /**
     * 删除内容, 上架中的内容不可删除
     */
    boolean deleteContent(Long id);

    /**
     * 批量上下架, 已是目标状态、不存在、上架不完整的内容跳过
     */
    void batchShelfContent(List<Long> idList, CommonEnum.YesOrNo isEnabled);

    /**
     * 渠道/供应商/消费者端分页查已上架且对应渠道可见的内容
     */
    IPage<LearningContentRes> visibleContentPage(LearningContentQuery query);

    /**
     * 渠道/供应商/消费者端按主键查已上架且对应渠道可见的内容
     */
    LearningContentRes visibleContentDetail(Long id);

    /**
     * 收藏或取消收藏内容, 收藏人取当前登录人
     *
     * <p>收藏为幂等动作, 已收藏时再次收藏无变更</p>
     *
     * @param courseId  内容主键
     * @param isCollect 目标状态 1-收藏 0-取消收藏
     */
    void collect(Long courseId, CommonEnum.YesOrNo isCollect);

    /**
     * 分页查当前登录人的收藏内容, 按收藏时间倒序, 身份口径固定 PLATFORM
     *
     * <p>userId 与 identity 由服务端覆写, 已删除的内容不返回</p>
     *
     * @param query 查询条件
     * @return 分页结果, 内容视图携带收藏时间
     */
    IPage<LearningContentRes> pageCollect(LearningCollectQuery query);

    /**
     * 查当前登录人最近学习的内容, 按最近学习时间倒序, 身份口径固定 PLATFORM
     *
     * <p>观看记录按内容聚合取最近一次观看时间, 观看记录走缓冲批量落库存在秒级延迟</p>
     *
     * @param limit 返回条数上限, 为空或非正取默认值
     * @return 最近学习列表, 永远非 null
     */
    List<LearningRecentRes> recentLearning(Integer limit);
}
