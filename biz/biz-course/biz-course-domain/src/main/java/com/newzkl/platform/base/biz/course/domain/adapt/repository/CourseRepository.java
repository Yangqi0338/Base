package com.newzkl.platform.base.biz.course.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.model.course.query.CourseQuery;
import com.newzkl.platform.base.biz.course.model.course.req.CourseDetailReq;
import com.newzkl.platform.base.biz.course.model.course.req.CourseReq;
import com.newzkl.platform.base.biz.course.model.course.res.CourseRes;
import com.newzkl.platform.base.biz.course.model.course.vo.CourseExpandVO;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningContentQuery;
import com.newzkl.platform.base.biz.course.model.learning.req.LearningContentReq;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningContentRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;

import java.time.LocalDate;
import java.util.List;

/**
 * 课程仓储端口
 *
 * @author KC
 */
public interface CourseRepository {

    /**
     * 新增或更新课程基础信息
     *
     * @param req 课程请求
     * @return 课程主键
     */
    Long saveBase(CourseReq req);

    /**
     * 更新课程详情(封面/轮播/视频/富文本)
     *
     * @param req 课程详情请求
     * @return 是否更新成功
     */
    boolean saveDetail(CourseDetailReq req);

    /**
     * 按主键查课程, 身份口径按 CHANNEL(渠道商课程), 学习内容走 detailLearning
     *
     * @param id 课程主键
     * @return 课程视图, 不存在返回 null
     */
    CourseRes detail(Long id);

    /**
     * 按课程编码查课程
     *
     * @param courseNo 课程编码
     * @return 课程视图, 不存在返回 null
     */
    CourseRes getByCourseNo(String courseNo);

    /**
     * 分页查课程
     *
     * @param query 查询条件
     * @return 分页结果
     */
    Page<CourseRes> pageList(CourseQuery query);

    /**
     * 按分类查课程列表
     *
     * @param categoryId 课程分类主键
     * @return 课程列表, 永远非 null
     */
    List<CourseRes> listByCategoryId(Long categoryId);

    /**
     * 更新启用状态(上下架)
     *
     * @param id        课程主键
     * @param isEnabled 启用状态 1-启用 0-禁用
     * @return 是否更新成功
     */
    boolean updateEnabled(Long id, CommonEnum.YesOrNo isEnabled);

    /**
     * 实际购买数递增
     *
     * @param id 课程主键
     * @return 是否更新成功
     */
    boolean addPurchaseCount(Long id);

    /**
     * 回填章节统计冗余字段
     *
     * @param id                       课程主键
     * @param chapterCount             章节总数
     * @param totalDurationCentisecond 总时长, 单位百分秒
     * @return 是否更新成功
     */
    boolean updateChapterStat(Long id, Integer chapterCount, Long totalDurationCentisecond);

    /**
     * 统计分类下课程数
     *
     * @param categoryId 课程分类主键
     * @return 课程数
     */
    long countByCategoryId(Long categoryId);

    /**
     * 统计讲师下课程数
     *
     * @param lecturerId 讲师主键
     * @return 课程数
     */
    long countByLecturerId(Long lecturerId);

    /**
     * 逻辑删除课程
     *
     * @param idList 课程主键列表
     * @return 是否删除成功
     */
    boolean delete(List<Long> idList);

    /**
     * 恢复已逻辑删除的课程
     *
     * @param id 课程主键
     * @return 是否恢复成功
     */
    boolean recover(Long id);

    /**
     * 按标题模糊 + 分类精确解析课程ID集合
     *
     * <p>供已购课程列表按课程属性收窄使用; 两条件皆空返回空集合(调用方据此判定不收窄)。</p>
     *
     * @param title      课程标题, 模糊; 可空
     * @param categoryId 课程分类ID, 精确; 可空
     * @return 命中课程ID集合, 永远非 null
     */
    List<Long> listIdsByTitleAndCategory(String title, Long categoryId);

    /**
     * 新增或更新学习内容
     *
     * <p>新增时按 {@link com.newzkl.platform.base.common.core.utils.generator.BusinessType#LEARNING_CONTENT}
     * 发号器生成 {@code NP} 前缀编号(标准业务码格式), 身份口径固定 PLATFORM,
     * 上架状态固定已上架; 分类ID/渠道/发布时间/排序值等由学习入参同名映射落库。</p>
     *
     * @param req    学习内容入参
     * @param expand 服务端回填的扩展快照(分类名称/发布人名称), 写时定格
     * @return 内容主键
     */
    Long saveLearning(LearningContentReq req, CourseExpandVO expand);

    /**
     * 分页查对应身份可见学习内容
     *
     * <p>可见性口径单点: 平台发布+上架中+对应渠道+已到发布时间;
     * 排序按查询 {@code sortType}: 综合排序(默认, sort_value 倒序、近7天发布优先、发布时间倒序)/
     * 最新发布(发布时间倒序)/最多学习(热度指数倒序), 均以主键倒序收尾;
     * 回填 contentNo/summary/publisherId/channels/latestFlag/expand 快照等卡片字段。</p>
     *
     * @param query 查询条件(标题/分类过滤/排序方式)
     * @return 分页结果
     */
    Page<LearningContentRes> pageVisible(LearningContentQuery query);

    /**
     * 按查询条件取对应身份可见学习内容前 N 条
     *
     * <p>可见性口径与排序同 {@link #pageVisible(LearningContentQuery)}, 按条数上限截断</p>
     *
     * @param query 查询条件(分类过滤/排序方式)
     * @param limit 返回条数上限, 非正取默认条数
     * @return 内容视图列表, 永远非 null
     */
    List<LearningContentRes> listVisible(LearningContentQuery query, int limit);

    /**
     * 按主键查对应身份可见学习内容
     *
     * <p>可见性口径同 {@link #pageVisible(LearningContentQuery)}, 不可见返回 null。</p>
     *
     * @param id 内容主键
     * @return 内容视图, 不可见或不存在返回 null
     */
    LearningContentRes detailVisible(Long id);

    /**
     * 按主键查学习内容详情
     *
     * @param id 内容主键
     * @return 学习内容视图, 不存在返回 null
     */
    LearningContentRes detailLearning(Long id);

    /**
     * 分页查学习内容
     *
     * @param query 查询条件
     * @return 分页结果
     */
    Page<LearningContentRes> pageLearning(LearningContentQuery query);

    /**
     * 按主键集合查学习内容, 身份口径固定 PLATFORM, 不校验上下架
     *
     * @param idList 内容主键集合
     * @return 学习内容视图列表, 永远非 null
     */
    List<LearningContentRes> listLearningByIds(List<Long> idList);

    /**
     * 更新上下架状态并初始化热度指数
     *
     * <p>上架时对未初始化内容(hot_value=0)随机初始化热度指数, 与状态更新同一次落库;
     * 已初始化内容传 0 保持原值</p>
     *
     * @param id            内容主键
     * @param isEnabled     目标状态 1-上架 0-下架
     * @param initHeatValue 热度指数初始化值, 0 表示不初始化保持原值
     */
    void updateEnabledWithInitHeat(Long id, CommonEnum.YesOrNo isEnabled, long initHeatValue);

    /**
     * 热度指数原子累加
     *
     * <p>单次 UPDATE 原子完成 {@code hot_value = hot_value + ?}</p>
     *
     * @param id       内容主键
     * @param heatIncr 热度指数增量
     */
    void incrHeat(Long id, long heatIncr);

    /**
     * 查热度指数每日自增候选内容
     *
     * <p>口径: 身份固定 PLATFORM 且上架中且已初始化(hot_value>0)且发布日在 [统计日-29, 统计日] 内,
     * 即自增窗口第 1~30 天的内容</p>
     *
     * @param statDate 统计日
     * @return 候选内容视图列表(含主键/发布时间), 永远非 null
     */
    List<LearningContentRes> listHeatIncrementCandidates(LocalDate statDate);
}
