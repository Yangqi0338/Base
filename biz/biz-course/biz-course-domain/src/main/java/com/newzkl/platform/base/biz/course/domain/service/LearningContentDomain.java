package com.newzkl.platform.base.biz.course.domain.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningCategoryContentQuery;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningCollectQuery;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningContentQuery;
import com.newzkl.platform.base.biz.course.model.learning.req.LearningContentReq;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningCategoryContentRes;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningContentRes;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningRecentRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;

import java.time.LocalDate;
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
     * 供应商/渠道商端分页查已上架且对应渠道可见的内容
     */
    IPage<LearningContentRes> visibleContentPage(LearningContentQuery query);

    /**
     * 供应商/渠道商端按主键查已上架且对应渠道可见的内容
     */
    LearningContentRes visibleContentDetail(Long id);

    /**
     * 供应商/渠道商端按分类批量查可见内容, 首页分区卡片用
     *
     * <p>每个查询项独立走可见性查询, 返回顺序与入参一致; 单项可见性口径同
     * {@link #visibleContentPage(LearningContentQuery)}, 无可见内容的分类返回空集合不剔除</p>
     *
     * @param queries 分类查询项列表, 空列表报参数错误, 超过上限静默截断
     * @return 按分类分组的内容列表, 永远非 null
     */
    List<LearningCategoryContentRes> listCategoryVisibleContent(List<LearningCategoryContentQuery> queries);

    /**
     * 收藏或取消收藏内容, 收藏人取当前登录人
     *
     * <p>收藏为幂等动作, 已收藏时再次收藏无变更; 仅新增收藏行(course_collect 首次 insert)
     * 随机加 80~100 热度分, 取消再收藏恢复删除行不加分(防刷分), 收藏行为不进访问统计宽表</p>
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
     * <p>学习记录复用章节观看记录表, 访问详情即记录, 章节观看走缓冲批量落库存在秒级延迟</p>
     *
     * @param limit 返回条数上限, 为空或非正取默认值
     * @return 最近学习列表, 永远非 null
     */
    List<LearningRecentRes> recentLearning(Integer limit);

    /**
     * 热度指数每日自增, 供 xxl-job 每日调用
     *
     * <p>对自增窗口第 1~30 天的上架中内容按发布日分段随机加分: 第 1~7 天加 50~200,
     * 第 8~30 天加 10~100, 满 30 天不再加分; 未初始化(hot_value=0)的存量内容不参与,
     * 窗口锚定发布时间, 下架期间不加分也不顺延</p>
     *
     * @param statDate 统计日
     */
    void dailyIncrementHeat(LocalDate statDate);

    /**
     * 有效访问 UV 计热度分
     *
     * <p>UV 去重由统计消费方按内容/账号/统计日唯一键保证, 调用方须确保同一账号同内容同统计日
     * 仅回调一次; 统计日取事件访问时间(迟到消息口径正确)</p>
     *
     * @param courseId 内容主键
     */
    void incrVisitHeat(Long courseId);
}
