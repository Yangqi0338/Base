package com.newzkl.platform.base.biz.course.infrastructure.adapt.repository;

import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseRepository;
import com.newzkl.platform.base.biz.course.infrastructure.convert.CourseUnitConverter;
import com.newzkl.platform.base.biz.course.infrastructure.dao.CourseDAO;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseDO;
import com.newzkl.platform.base.biz.course.model.course.enums.LearningChannel;
import com.newzkl.platform.base.biz.course.model.course.enums.LearningContentSortType;
import com.newzkl.platform.base.biz.course.model.course.query.CourseQuery;
import com.newzkl.platform.base.biz.course.model.course.req.CourseDetailReq;
import com.newzkl.platform.base.biz.course.model.course.req.CourseReq;
import com.newzkl.platform.base.biz.course.model.course.res.CourseRes;
import com.newzkl.platform.base.biz.course.model.course.vo.CourseExpandVO;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningContentQuery;
import com.newzkl.platform.base.biz.course.model.learning.req.LearningContentReq;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningContentRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * 课程仓储实现
 *
 * <p>价格列单位为分, 入参单位为元, 换算在仓储实现完成。</p>
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class CourseRepositoryImpl extends RepositorySupport implements CourseRepository {
    /**
     * 可见学习内容默认条数上限
     */
    private static final int DEFAULT_VISIBLE_LIMIT = 10;

    private final CourseDAO courseDAO;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveBase(CourseReq req) {
        // 价格已 Money↔Money 同名同型, TransferUtils 直拷, 无需排除+手工换算
        CourseDO courseDO = TransferUtils.transfer(req, CourseDO::new);
        courseDO.setIdentity(req.getIdentity());
        courseDO.setExpand(TransferUtils.transfer(req, CourseExpandVO.class));
        courseDAO.insertOrUpdate(courseDO);
        return courseDO.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveLearning(LearningContentReq req, CourseExpandVO expand) {
        CourseDO courseDO = TransferUtils.transfer(req, CourseDO::new);
        // 字段名不同: 摘要→简介, 发布人→讲师; 分类ID集合→逗号串列
        courseDO.setIntro(req.getSummary());
        courseDO.setLecturerId(req.getPublisherId());
        courseDO.setCategoryId(req.getCategoryIds());
        courseDO.setChannels(LearningChannel.encode(req.getChannels()));
        // 身份口径固定平台学习内容, 写入默认已上架, 虚拟购买次数默认 0
        courseDO.setIdentity(AccountEnum.Identity.PLATFORM);
        courseDO.setIsEnabled(CommonEnum.YesOrNo.YES);
        courseDO.setVirtualPurchaseCount(0);
        if (req.getId() == null) {
            courseDO.setCourseNo(nextPlatformCourseNo());
        }
        // 分类名称/发布人名称快照由领域服务校验时回填, 写时定格
        courseDO.setExpand(expand);
        courseDAO.insertOrUpdate(courseDO);
        return courseDO.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveDetail(CourseDetailReq req) {
        CourseDO courseDO = new CourseDO();
        courseDO.setId(req.getId());
        courseDO.setCoverImage(req.getCoverImage());
        courseDO.setCarouselImages(req.getCarouselImages());
        courseDO.setVideoUrl(req.getVideoUrl());
        courseDO.setDetails(req.getDetails());
        return courseDAO.updateById(courseDO) > 0;
    }

    @Override
    public CourseRes detail(Long id) {
        if (id == null) {
            return null;
        }
        // 走 getLw 附带 identity=CHANNEL 口径, 学习内容ID传入时返回 null(记录不存在)
        CourseQuery query = new CourseQuery();
        query.setIdList(List.of(id));
        query.setIdentity(AccountEnum.Identity.CHANNEL);
        return toRes(getOne(courseDAO, courseDAO.getLw(query)));
    }

    @Override
    public CourseRes getByCourseNo(String courseNo) {
        if (courseNo == null || courseNo.isBlank()) {
            return null;
        }
        CourseQuery query = new CourseQuery();
        query.setCourseNo(courseNo);
        return toRes(getOne(courseDAO, courseDAO.getLw(query)));
    }

    @Override
    public Page<CourseRes> pageList(CourseQuery query) {
        Page<CourseDO> page = courseDAO.selectPage(RepositorySupport.page(query), courseDAO.getLw(query));
        return TransferUtils.transferPage(page, this::toRes);
    }

    @Override
    public List<CourseRes> listByCategoryId(Long categoryId) {
        CourseQuery query = new CourseQuery();
        query.setCategoryId(categoryId);
        query.setIsEnabled(CommonEnum.YesOrNo.YES);
        return TransferUtils.transfers(courseDAO.selectList(courseDAO.getLw(query)), this::toRes);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateEnabled(Long id, CommonEnum.YesOrNo isEnabled) {
        CourseDO courseDO = new CourseDO();
        courseDO.setId(id);
        courseDO.setIsEnabled(isEnabled);
        return courseDAO.updateById(courseDO) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addPurchaseCount(Long id) {
        if (id == null) {
            // 原 eq(主键, null) 恒不命中, 保持 0 行更新返回 false
            return false;
        }
        CourseQuery query = new CourseQuery();
        query.setId(id);
        // TODO 空值可能+1会报错
        return courseDAO.update(null, courseDAO.getLw(query).toUpdate().setIncrBy(CourseDO::getPurchaseCount, 1)) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateChapterStat(Long id, Integer chapterCount, Long totalDurationCentisecond) {
        CourseDO courseDO = new CourseDO();
        courseDO.setId(id);
        courseDO.setChapterCount(chapterCount);
        courseDO.setTotalDurationCentisecond(totalDurationCentisecond);
        return courseDAO.updateById(courseDO) > 0;
    }

    @Override
    public List<Long> listIdsByTitleAndCategory(String title, Long categoryId) {
        CourseQuery query = new CourseQuery();
        query.setCategoryId(categoryId);
        query.setTitle(title);
        return listOneField(courseDAO, courseDAO.getLw(query), CourseDO::getId);
    }

    @Override
    public long countByCategoryId(Long categoryId) {
        CourseQuery query = new CourseQuery();
        query.setCategoryId(categoryId);
        return courseDAO.selectCount(courseDAO.getLw(query));
    }

    @Override
    public long countByLecturerId(Long lecturerId) {
        CourseQuery query = new CourseQuery();
        query.setLecturerId(lecturerId);
        return courseDAO.selectCount(courseDAO.getLw(query));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(List<Long> idList) {
        return courseDAO.deleteByIds(idList) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean recover(Long id) {
        return recoverDeleteById(id, CourseDO.class);
    }

    /**
     * DO 转 Res, 分转元、百分秒转秒、启用描述在此填充
     *
     * @param courseDO 课程数据对象
     * @return 课程视图, 入参为空返回 null
     */
    private CourseRes toRes(CourseDO courseDO) {
        if (courseDO == null) {
            return null;
        }
        // 价格 Money→Money 直拷; 仅时长(百分秒→秒)仍需换算
        // DO.categoryId 已改 List 承载逗号串列, 与 Res 单值类型不一致, 拷贝时排除防转换异常, 取首个单独回填
        CourseRes res = TransferUtils.transfer(courseDO, CourseRes::new,
                CopyOptions.create().setIgnoreProperties("categoryId"));
        res.setCategoryId(courseDO.getCategoryId() == null ? null
                : courseDO.getCategoryId().stream().findFirst().orElse(null));
        res.setTotalDurationSeconds(CourseUnitConverter.centisecondToSeconds(courseDO.getTotalDurationCentisecond()));
        return res;
    }

    /**
     * 取平台学习内容下一个编号
     *
     * <p>{@code NP} + 最大序号加一(含已删), 与唯一索引配合由调用方做冲突重试。</p>
     *
     * @return 编号, 如 {@code NP1}
     */
    private String nextPlatformCourseNo() {
        Long seq = courseDAO.maxPlatformCourseNoSeq();
        return "NP" + (seq == null ? 1 : seq + 1);
    }

    @Override
    public Page<LearningContentRes> pageVisible(LearningContentQuery query) {
        Page<CourseDO> page = courseDAO.selectPage(RepositorySupport.page(query), visibleLw(query, SecurityUtils.getIdentity()));
        return TransferUtils.transferPage(page, this::toLearningContentRes);
    }

    @Override
    public List<LearningContentRes> listVisible(LearningContentQuery query, int limit) {
        BaseLambdaQueryWrapper<CourseDO> wrapper = visibleLw(query, SecurityUtils.getIdentity());
        // 可见性构建已以 ORDER BY 收尾, LIMIT 追加其后
        wrapper.last(visibleOrderBy(query.getSortType()) + " LIMIT " + (limit <= 0 ? DEFAULT_VISIBLE_LIMIT : limit));
        return TransferUtils.transfers(courseDAO.selectList(wrapper), this::toLearningContentRes);
    }

    @Override
    public LearningContentRes detailVisible(Long id) {
        if (id == null) {
            return null;
        }
        LearningContentQuery query = new LearningContentQuery();
        query.setIdList(List.of(id));
        return toLearningContentRes(getOne(courseDAO, visibleLw(query, SecurityUtils.getIdentity())));
    }

    /**
     * 构建可见性查询条件
     */
    private BaseLambdaQueryWrapper<CourseDO> visibleLw(LearningContentQuery query, AccountEnum.Identity identity) {
        BaseLambdaQueryWrapper<CourseDO> wrapper = new BaseLambdaQueryWrapper<CourseDO>()
                .notNullEq(CourseDO::getIdentity, AccountEnum.Identity.PLATFORM)
                .notNullEq(CourseDO::getIsEnabled, CommonEnum.YesOrNo.YES);

        // 供应商匹配 SUPPLIER(1)，渠道商匹配 CHANNEL(2)，消费者匹配 CONSUMER(3)
        // 脉脉通渠道商登录也视为渠道商，匹配 CHANNEL(2) 的内容
        if (identity == AccountEnum.Identity.SUPPLIER) {
            wrapper.findInSet(CourseDO::getChannels, String.valueOf(LearningChannel.SUPPLIER.getCode()));
        } else if (identity == AccountEnum.Identity.CHANNEL || identity == AccountEnum.Identity.MMT_CHANNEL) {
            wrapper.findInSet(CourseDO::getChannels, String.valueOf(LearningChannel.CHANNEL.getCode()));
        } else if (identity == AccountEnum.Identity.MEMBER) {
            wrapper.findInSet(CourseDO::getChannels, String.valueOf(LearningChannel.CONSUMER.getCode()));
        }

        wrapper.notEmptyIn(CourseDO::getId, query.getIdList())
                .notEmptyLike(CourseDO::getTitle, query.getTitle());
        appendCategoryFilter(wrapper, query.getCategoryIds());
        // 未设置发布时间的内容对渠道不可见; 时间口径与收藏/最近学习 join SQL 的 NOW() 保持一致
        wrapper.isNotNull(CourseDO::getPublishTime);
        wrapper.apply("publish_time <= NOW()");
        wrapper.last(visibleOrderBy(query.getSortType()));
        return wrapper;
    }

    /**
     * 按排序方式取可见内容 ORDER BY 片段
     *
     * @param sortType 排序方式, 为空按综合排序
     */
    private String visibleOrderBy(LearningContentSortType sortType) {
        if (sortType == LearningContentSortType.LATEST) {
            return " ORDER BY publish_time DESC, id DESC";
        }
        if (sortType == LearningContentSortType.MOST_LEARNED) {
            return " ORDER BY hot_value DESC, id DESC";
        }

        // 默认可见学习内容综合排序, 热度倒序、近7天发布优先、发布时间倒序、主键倒序
        return " ORDER BY sort_value DESC, "
                + "(CASE WHEN publish_time >= DATE_SUB(NOW(), INTERVAL 7 DAY) THEN 1 ELSE 0 END) DESC, "
                + "publish_time DESC, id DESC";
    }

    /**
     * 按主键查学习内容详情
     *
     * @param id 内容主键
     * @return 学习内容视图, 不存在返回 null
     */
    @Override
    public LearningContentRes detailLearning(Long id) {
        if (id == null) {
            return null;
        }
        CourseQuery query = new CourseQuery();
        query.setIdList(List.of(id));
        query.setIdentity(AccountEnum.Identity.PLATFORM);
        return toLearningContentRes(getOne(courseDAO, courseDAO.getLw(query)));
    }

    /**
     * 分页查学习内容
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @Override
    public Page<LearningContentRes> pageLearning(LearningContentQuery query) {
        BaseLambdaQueryWrapper<CourseDO> wrapper = new BaseLambdaQueryWrapper<CourseDO>()
                .notNullEq(CourseDO::getIdentity, AccountEnum.Identity.PLATFORM)
                .notEmptyEq(CourseDO::getCourseNo, query.getContentNo())
                .notEmptyLike(CourseDO::getTitle, query.getTitle())
                .notNullEq(CourseDO::getIsEnabled, query.getIsEnabled());
        appendCategoryFilter(wrapper, query.getCategoryIds());
        appendChannelFilter(wrapper, query.getChannels());
        wrapper.orderBy(query);
        Page<CourseDO> page = courseDAO.selectPage(RepositorySupport.page(query), wrapper);
        return TransferUtils.transferPage(page, this::toLearningContentRes);
    }

    @Override
    public List<LearningContentRes> listLearningByIds(List<Long> idList) {
        if (idList == null || idList.isEmpty()) {
            return Collections.emptyList();
        }
        CourseQuery query = new CourseQuery();
        query.setIdList(idList);
        query.setIdentity(AccountEnum.Identity.PLATFORM);
        return TransferUtils.transfers(courseDAO.selectList(courseDAO.getLw(query)), this::toLearningContentRes);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateEnabledWithInitHeat(Long id, CommonEnum.YesOrNo isEnabled, long initHeatValue) {
        if (id == null) {
            return;
        }
        CourseDO courseDO = new CourseDO();
        courseDO.setId(id);
        courseDO.setIsEnabled(isEnabled);
        if (initHeatValue > 0) {
            courseDO.setHotValue(initHeatValue);
        }
        courseDAO.updateById(courseDO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrHeat(Long id, long heatIncr) {
        if (id == null || heatIncr <= 0) {
            // 原 eq(主键, null) 恒不命中, 保持 0 行更新返回 false
            return;
        }
        CourseQuery query = new CourseQuery();
        query.setId(id);
        courseDAO.update(null, courseDAO.getLw(query).toUpdate()
                .setIncrBy(CourseDO::getHotValue, heatIncr));
    }

    @Override
    public List<LearningContentRes> listHeatIncrementCandidates(LocalDate statDate) {
        if (statDate == null) {
            return Collections.emptyList();
        }
        // 自增窗口第 1~30 天: 发布日落在 [统计日-29, 统计日], hot_value>0 过滤存量哨兵
        BaseLambdaQueryWrapper<CourseDO> wrapper = new BaseLambdaQueryWrapper<CourseDO>()
                .notNullEq(CourseDO::getIdentity, AccountEnum.Identity.PLATFORM)
                .notNullEq(CourseDO::getIsEnabled, CommonEnum.YesOrNo.YES);
        wrapper.gt(CourseDO::getHotValue, 0L);
        wrapper.ge(CourseDO::getPublishTime, statDate.minusDays(29).atStartOfDay());
        wrapper.lt(CourseDO::getPublishTime, statDate.plusDays(1).atStartOfDay());
        return TransferUtils.transfers(courseDAO.selectList(wrapper), this::toLearningContentRes);
    }

    /**
     * 追加分类过滤条件, 多值 FIND_IN_SET OR 命中
     *
     * @param wrapper     查询条件
     * @param categoryIds 分类ID集合, 空不追加
     */
    private void appendCategoryFilter(BaseLambdaQueryWrapper<CourseDO> wrapper, List<Long> categoryIds) {
        if (CollUtil.isEmpty(categoryIds)) {
            return;
        }
        wrapper.findInSet(CourseDO::getCategoryId, CollUtil.join(categoryIds, ","));
    }

    /**
     * 追加可见渠道过滤条件, 多值 FIND_IN_SET OR 命中
     *
     * @param wrapper  查询条件
     * @param channels 渠道集合, 空不追加
     */
    private void appendChannelFilter(BaseLambdaQueryWrapper<CourseDO> wrapper, List<LearningChannel> channels) {
        if (CollUtil.isEmpty(channels)) {
            return;
        }
        wrapper.findInSet(CourseDO::getChannels,
                CollUtil.join(channels, ",", channel -> String.valueOf(channel.getCode())));
    }

    /**
     * DO 转学习内容 Res, 编号/摘要/发布人改映射, 附加学习回显字段填充
     *
     * <p>渠道串/最新标记在此填充; 分类名/发布人名读 expand 快照平铺回显, 写时定格改名不回溯。</p>
     *
     * @param courseDO 课程数据对象
     * @return 学习内容视图, 入参为空返回 null
     */
    private LearningContentRes toLearningContentRes(CourseDO courseDO) {
        if (courseDO == null) {
            return null;
        }
        LearningContentRes res = TransferUtils.transfer(courseDO, LearningContentRes::new);
        res.setContentNo(courseDO.getCourseNo());
        res.setSummary(courseDO.getIntro());
        res.setPublisherId(courseDO.getLecturerId());
        res.setChannels(LearningChannel.decode(courseDO.getChannels()));
        res.setLatestFlag(courseDO.getPublishTime() != null && courseDO.getPublishTime().isAfter(LocalDateTime.now().minusDays(7)));
        return res;
    }
}
