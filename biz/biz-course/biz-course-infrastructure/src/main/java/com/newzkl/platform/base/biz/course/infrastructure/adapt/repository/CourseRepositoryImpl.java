package com.newzkl.platform.base.biz.course.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseRepository;
import com.newzkl.platform.base.biz.course.infrastructure.convert.CourseUnitConverter;
import com.newzkl.platform.base.biz.course.infrastructure.dao.CourseDAO;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseDO;
import com.newzkl.platform.base.biz.course.model.course.enums.LearningChannel;
import com.newzkl.platform.base.biz.course.model.course.query.CourseQuery;
import com.newzkl.platform.base.biz.course.model.course.req.CourseDetailReq;
import com.newzkl.platform.base.biz.course.model.course.req.CourseReq;
import com.newzkl.platform.base.biz.course.model.course.res.CourseRes;
import com.newzkl.platform.base.biz.course.model.course.vo.CourseExpandVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程仓储实现
 *
 * <p>价格入参单位元({@code Double})、库中单位分({@code Long}), 时长冗余字段库中单位百分秒,
 * 换算全部经 {@link CourseUnitConverter} 于读写边界完成。价格字段名在 Req/Res 与 DO 中同名异型,
 * Hutool 会静默按数值直拷造成量级错误, 故一律排除自动拷贝后显式换算填充。</p>
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class CourseRepositoryImpl extends RepositorySupport implements CourseRepository {

    private final CourseDAO courseDAO;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveBase(CourseReq req) {
        // 价格已 Money↔Money 同名同型, TransferUtils 直拷, 无需排除+手工换算
        CourseDO courseDO = TransferUtils.transfer(req, CourseDO::new);
        // req.categoryId 为单值 Long, DO 已改 List 承载逗号串列, 直拷断开需显式包装
        courseDO.setCategoryId(req.getCategoryId() == null ? null : List.of(req.getCategoryId()));
        courseDO.setExpand(TransferUtils.transfer(req, CourseExpandVO.class));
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
        return courseDAO.update(null,
                courseDAO.getLw(query).toUpdate().setIncrBy(CourseDO::getPurchaseCount, 1)) > 0;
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
        return recoverDeleteById(id,CourseDO.class);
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
        CourseRes res = TransferUtils.transfer(courseDO, CourseRes::new);
        // DO.categoryId 已改 List 承载逗号串列, 课程侧契约仍为单值, 取首个
        res.setCategoryId(courseDO.getCategoryId() == null ? null
                : courseDO.getCategoryId().stream().findFirst().orElse(null));
        res.setTotalDurationSeconds(CourseUnitConverter.centisecondToSeconds(courseDO.getTotalDurationCentisecond()));
        return res;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveLearningBase(CourseReq req) {
        CourseDO courseDO = TransferUtils.transfer(req, CourseDO::new);
        // 学习侧字段显式装配: 多分类ID集合/渠道枚举串; 分类名/发布人名快照经同名拷贝入 expand
        courseDO.setCategoryId(req.getCategoryIds());
        courseDO.setChannels(LearningChannel.encode(req.getChannels()));
        courseDO.setIdentity(req.getIdentity());
        courseDO.setExpand(TransferUtils.transfer(req, CourseExpandVO.class));
        courseDAO.insertOrUpdate(courseDO);
        return courseDO.getId();
    }

    @Override
    public String nextPlatformCourseNo() {
        Long seq = courseDAO.maxPlatformCourseNoSeq();
        return "NP" + (seq == null ? 1 : seq + 1);
    }

    @Override
    public Page<CourseRes> pageLearning(CourseQuery query) {
        query.setIdentity(AccountEnum.Identity.PLATFORM);
        Page<CourseDO> page = courseDAO.selectPage(RepositorySupport.page(query), courseDAO.getLw(query));
        return TransferUtils.transferPage(page, this::toLearningRes);
    }

    @Override
    public CourseRes detailLearning(Long id) {
        if (id == null) {
            return null;
        }
        CourseQuery query = new CourseQuery();
        query.setIdList(List.of(id));
        query.setIdentity(AccountEnum.Identity.PLATFORM);
        return toLearningRes(getOne(courseDAO, courseDAO.getLw(query)));
    }

    @Override
    public Page<CourseRes> pageSupplierVisible(CourseQuery query) {
        Page<CourseDO> page = courseDAO.selectPage(RepositorySupport.page(query), supplierVisibleLw(query));
        return TransferUtils.transferPage(page, this::toLearningRes);
    }

    @Override
    public CourseRes detailSupplierVisible(Long id) {
        if (id == null) {
            return null;
        }
        CourseQuery query = new CourseQuery();
        query.setIdList(List.of(id));
        return toLearningRes(getOne(courseDAO, supplierVisibleLw(query)));
    }

    /**
     * 供应商可见性口径单点 wrapper
     *
     * <p>可见 = 平台发布 + 上架中 + 含供应商渠道 + 已设置且已到发布时间;
     * 叠加查询条件后追加三级综合排序(排序值倒序、近7天发布优先、发布时间倒序、主键倒序)。</p>
     *
     * @param query 查询条件
     * @return 查询条件包装, 恒非 null
     */
    private BaseLambdaQueryWrapper<CourseDO> supplierVisibleLw(CourseQuery query) {
        BaseLambdaQueryWrapper<CourseDO> wrapper = (BaseLambdaQueryWrapper<CourseDO>) new BaseLambdaQueryWrapper<CourseDO>()
                .notNullEq(CourseDO::getIdentity, AccountEnum.Identity.PLATFORM)
                .notNullEq(CourseDO::getIsEnabled, CommonEnum.YesOrNo.YES)
                .findInSet(CourseDO::getChannels, AccountEnum.Identity.SUPPLIER.name())
                .notEmptyIn(CourseDO::getId, query.getIdList())
                .notEmptyLike(CourseDO::getTitle, query.getTitle())
                .findInSet(CourseDO::getCategoryId,
                        query.getCategoryId() == null ? null : String.valueOf(query.getCategoryId()))
                .in(CourseDO::getCategoryId, query.getCategoryIds() == null ? null : query.getCategoryIds().stream().map(String::valueOf).toList());
        // 未设置发布时间的内容对供应商不可见; 时间口径与收藏/最近学习 join SQL 的 NOW() 保持一致
        wrapper.isNotNull(CourseDO::getPublishTime);
        wrapper.apply("publish_time <= NOW()");
        wrapper.last(" ORDER BY sort_value DESC, "
                + "(CASE WHEN publish_time >= DATE_SUB(NOW(), INTERVAL 7 DAY) THEN 1 ELSE 0 END) DESC, "
                + "publish_time DESC, id DESC");
        return wrapper;
    }

    /**
     * DO 转学习内容 Res, 附加学习回显字段填充
     *
     * <p>渠道串/最新标记在此填充; 分类名/发布人名读 expand 快照回显, 写时定格改名不回溯。</p>
     *
     * @param courseDO 课程数据对象
     * @return 学习内容视图, 入参为空返回 null
     */
    private CourseRes toLearningRes(CourseDO courseDO) {
        CourseRes res = toRes(courseDO);
        if (res == null) {
            return null;
        }
        res.setChannels(LearningChannel.decode(courseDO.getChannels()));
        res.setSortValue(courseDO.getSortValue());
        CourseExpandVO expand = courseDO.getExpand();
        res.setCategoryNames(expand == null || expand.getCategoryNames() == null ? List.of() : expand.getCategoryNames());
        res.setPublisherName(expand == null ? null : expand.getLecturerName());
        res.setLatestFlag(courseDO.getPublishTime() != null && courseDO.getPublishTime().isAfter(LocalDateTime.now().minusDays(7)));
        return res;
    }
}
