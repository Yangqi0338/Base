package com.newzkl.platform.base.biz.course.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.course.domain.adapt.api.OrderPayApi;
import com.newzkl.platform.base.biz.course.domain.adapt.api.OrderPayCommand;
import com.newzkl.platform.base.biz.course.domain.adapt.api.PayResultDTO;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.*;
import com.newzkl.platform.base.biz.course.domain.service.CourseChapterWatchRecordDomain;
import com.newzkl.platform.base.biz.course.domain.service.CourseDomain;
import com.newzkl.platform.base.biz.course.model.category.query.CourseCategoryQuery;
import com.newzkl.platform.base.biz.course.model.category.req.CourseCategoryReq;
import com.newzkl.platform.base.biz.course.model.category.res.CourseCategoryRes;
import com.newzkl.platform.base.biz.course.model.chapter.query.CourseChapterQuery;
import com.newzkl.platform.base.biz.course.model.chapter.req.CourseChapterReq;
import com.newzkl.platform.base.biz.course.model.chapter.res.CourseChapterRes;
import com.newzkl.platform.base.biz.course.model.chapter.res.CourseChapterStatRes;
import com.newzkl.platform.base.biz.course.model.course.query.CourseQuery;
import com.newzkl.platform.base.biz.course.model.course.req.CourseDetailReq;
import com.newzkl.platform.base.biz.course.model.course.req.CourseReq;
import com.newzkl.platform.base.biz.course.model.course.res.AppCourseRes;
import com.newzkl.platform.base.biz.course.model.course.res.CourseRes;
import com.newzkl.platform.base.biz.course.model.lecturer.res.LecturerRes;
import com.newzkl.platform.base.biz.course.model.purchase.query.UserPurchasedCoursePageReq;
import com.newzkl.platform.base.biz.course.model.purchase.req.CoursePurchaseReq;
import com.newzkl.platform.base.biz.course.model.purchase.res.CoursePurchaseCreateRes;
import com.newzkl.platform.base.biz.course.model.purchase.res.UserPurchasedCourseRes;
import com.newzkl.platform.base.biz.course.model.watch.res.CourseChapterWatchRecordRes;
import com.newzkl.platform.base.biz.course.model.watch.res.CourseWatchStatisticRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 课程领域服务实现
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CourseDomainImpl implements CourseDomain {

    private final CourseRepository courseRepository;
    private final CourseCategoryRepository courseCategoryRepository;
    private final CourseChapterRepository courseChapterRepository;
    private final CourseChapterWatchRecordRepository courseChapterWatchRecordRepository;
    private final CourseChapterWatchRecordDomain courseChapterWatchRecordDomain;
    private final CourseAccountRelationRepository courseAccountRelationRepository;
    private final LecturerRepository lecturerRepository;
    private final AccountApi accountApi;
    private final OrderPayApi orderPayApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseRes add(CourseReq req) {
        Long id = courseRepository.saveBase(req);
        return courseRepository.detail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseRes editBase(CourseReq req) {
        ThrowsException.isNull(req.getId(), BaseErrorCode.PARAM, "课程主键不能为空");
        CourseRes exist = courseRepository.detail(req.getId());
        ThrowsException.isNull(exist, BaseErrorCode.NODATA, "课程记录不存在");
        checkCategory(req);
        courseRepository.saveBase(req);
        return courseRepository.detail(req.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseRes editDetail(CourseDetailReq req) {
        ThrowsException.isNull(req.getId(), BaseErrorCode.PARAM, "课程主键不能为空");
        CourseRes exist = courseRepository.detail(req.getId());
        ThrowsException.isNull(exist, BaseErrorCode.NODATA, "课程记录不存在");
        courseRepository.saveDetail(req);
        return courseRepository.detail(req.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean enable(Long id) {
        return updateEnabled(id, CommonEnum.YesOrNo.YES);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean disable(Long id) {
        return updateEnabled(id, CommonEnum.YesOrNo.NO);
    }

    @Override
    public CourseRes getById(Long id) {
        CourseRes res = courseRepository.detail(id);
        ThrowsException.isNull(res, BaseErrorCode.NODATA, "课程记录不存在");
        return res;
    }

    @Override
    public CourseRes getByCourseNo(String courseNo) {
        ThrowsException.isBlank(courseNo, "课程编码不能为空");
        CourseRes res = courseRepository.getByCourseNo(courseNo);
        ThrowsException.isNull(res, BaseErrorCode.NODATA, "课程记录不存在");
        return res;
    }

    @Override
    public IPage<CourseRes> pageQuery(CourseQuery query) {
        resolveLecturerFilter(query);
        return courseRepository.pageList(query);
    }

    @Override
    public IPage<AppCourseRes> appPageQuery(CourseQuery query) {
        resolveLecturerFilter(query);
        Page<CourseRes> source = courseRepository.pageList(query);
        Page<AppCourseRes> target = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        List<AppCourseRes> records = TransferUtils.transfers(source.getRecords(), AppCourseRes::new);
        fillIsPay(records);
        target.setRecords(fillWatchCount(records));
        records.forEach(this::fillChapterList);
        return target;
    }

    /**
     * 解析金牌讲师筛选条件
     *
     * <p>课程表无讲师金牌标识, 需先按 {@code lecturer.is_top} 查出讲师主键集合, 再回滤课程;
     * 跨表条件由 domain 解析, 仓储只接收解析后的 {@code lecturerIds}。金牌码值非法时
     * 以空集合保持结果为空, 与原 {@code eq(isTop)} 恒不命中的口径一致。</p>
     *
     * @param query 课程查询条件
     */
    private void resolveLecturerFilter(CourseQuery query) {
        if (query.getIsTop() == null) {
            return;
        }
        query.setLecturerIds(lecturerRepository.idListByIsTop(query.getIsTop()));
    }

    @Override
    public AppCourseRes appGetById(Long id) {
        AppCourseRes detail = TransferUtils.transfer(getById(id), AppCourseRes.class);
        fillIsPay(fillWatchCount(fillLecturerInfo(List.of(detail))));
        fillChapterList(detail);
        return detail;
    }

    @Override
    public CourseRes appGetByCourseNo(String courseNo) {
        AppCourseRes detail = TransferUtils.transfer(getByCourseNo(courseNo), AppCourseRes.class);
        fillIsPay(fillWatchCount(fillLecturerInfo(List.of(detail))));
        fillChapterList(detail);
        return detail;
    }

    /**
     * 回填 C 端课程视图的讲师头像与讲师分类名称
     *
     * <p>课程侧讲师身份口径为 CHANNEL, 经 {@code lecturerRepository.detail} 逐个查询后
     * 内存拼装; 讲师ID为空或讲师缺失(已删)时静默跳过, 不阻断详情查询。</p>
     *
     * @param records C 端课程视图列表
     * @return 回填后的课程视图列表
     */
    private List<AppCourseRes> fillLecturerInfo(List<AppCourseRes> records) {
        List<Long> lecturerIdList = records.stream()
                .map(CourseRes::getLecturerId)
                .filter(Objects::nonNull)
                .distinct().toList();
        if (lecturerIdList.isEmpty()) {
            return records;
        }
        Map<Long, LecturerRes> lecturerMap = new HashMap<>(lecturerIdList.size());
        for (Long lecturerId : lecturerIdList) {
            LecturerRes lecturer = lecturerRepository.detail(lecturerId, AccountEnum.Identity.CHANNEL);
            if (lecturer != null) {
                lecturerMap.put(lecturerId, lecturer);
            }
        }
        records.forEach(item -> {
            LecturerRes lecturer = lecturerMap.get(item.getLecturerId());
            if (lecturer != null) {
                item.setLecturerAvatarUrl(lecturer.getAvatarUrl());
                item.setLecturerCategoryName(lecturer.getLecturerCategoryName());
            }
        });
        return records;
    }

    /**
     * 回填 C 端课程详情的章节列表与当前用户观看记录
     *
     * <p>按章节数升序查课程下全部章节回填到 {@code chapterList};
     * 课程免费标识由 {@link AppCourseRes#getIsFree()} 实时推导, 此处不设字段。
     * 同时回填当前用户对各章节的观看记录({@code watchRecord})用于断点续播,
     * 优先从 Redis 读取(plugin-bi 刷库时同步更新), miss 时穿透查 DB。
     * 用户未登录时跳过观看记录回填, 章节列表正常返回。</p>
     *
     * @param res 课程详情视图
     */
    private void fillChapterList(AppCourseRes res) {
        if (res.getId() == null) {
            return;
        }
        List<CourseChapterRes> chapters = courseChapterRepository.listByCourseId(res.getId());
        res.setChapterList(chapters);
        Long userId = accountApi.currentUserId();
        if (userId == null || chapters.isEmpty()) {
            return;
        }
        // 逐章节查 Redis 缓存或 DB
        for (CourseChapterRes chapter : chapters) {
            try {
                CourseChapterWatchRecordRes watchRecord = courseChapterWatchRecordRepository
                        .getByUserIdAndChapterId(userId, chapter.getId());
                chapter.setWatchRecord(watchRecord);
            } catch (Exception e) {
                log.error("[Course] 查询章节观看记录失败: userId={}, chapterId={}",
                        userId, chapter.getId(), e);
            }
        }
    }

    @Override
    public List<CourseRes> listByCategoryId(Long categoryId) {
        ThrowsException.isNull(categoryId, BaseErrorCode.PARAM, "课程分类主键不能为空");
        return courseRepository.listByCategoryId(categoryId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        return batchDelete(Collections.singletonList(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchDelete(List<Long> idList) {
        ThrowsException.isTrue(idList == null || idList.isEmpty(), BaseErrorCode.PARAM, "课程主键列表");
        for (Long id : idList) {
            ThrowsException.isNull(courseRepository.detail(id), BaseErrorCode.NODATA, "课程记录不存在");
        }
        return courseRepository.delete(idList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean recover(Long id) {
        ThrowsException.isNull(id, BaseErrorCode.PARAM, "课程主键不能为空");
        return courseRepository.recover(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addPurchaseCount(Long courseId) {
        ThrowsException.isNull(courseId, BaseErrorCode.PARAM, "课程主键不能为空");
        return courseRepository.addPurchaseCount(courseId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean refreshChapterStat(Long courseId) {
        if (courseId == null) {
            return false;
        }
        List<CourseChapterStatRes> statList =
                courseChapterRepository.batchStat(Collections.singletonList(courseId));
        int chapterCount = 0;
        long totalDuration = 0L;
        if (!statList.isEmpty()) {
            CourseChapterStatRes stat = statList.get(0);
            chapterCount = stat.getChapterCount() == null ? 0 : stat.getChapterCount();
            totalDuration = stat.getTotalDurationCentisecond() == null
                    ? 0L : stat.getTotalDurationCentisecond();
        }
        return courseRepository.updateChapterStat(courseId, chapterCount, totalDuration);
    }

    /**
     * 回填 C 端列表的已观看章节数
     *
     * <p>当前用户取不到时(未登录/兜底实现)统一回填 0, 不阻断列表查询。</p>
     *
     * @param records C 端课程列�?
     * @return 回填后的课程列表
     */
    private List<AppCourseRes> fillWatchCount(List<AppCourseRes> records) {
        if (records == null || records.isEmpty()) {
            return new ArrayList<>();
        }
        Long userId = accountApi.currentUserId();
        if (userId == null) {
            records.forEach(item -> item.setWatchCount(0));
            return records;
        }
        List<Long> courseIdList = records.stream().map(CourseRes::getId).toList();
        List<CourseWatchStatisticRes> statList =
                courseChapterWatchRecordRepository.batchStatWatchedChapter(userId, courseIdList);
        Map<Long, Integer> statMap = new HashMap<>(statList.size());
        statList.forEach(item -> statMap.put(item.getCourseId(),
                item.getWatchedChapterCount() == null ? 0 : item.getWatchedChapterCount()));
        records.forEach(item -> item.setWatchCount(statMap.getOrDefault(item.getId(), 0)));
        return records;
    }

    /**
     * 回填当前用户是否已购买课程
     *
     * <p>取登录用户查支付成功的购买记录(course_purchase_record), 无登录态按未购买处理;
     * 管理端查询不经此装配, isPay 保持默认 {@link CommonEnum.YesOrNo#NO}</p>
     *
     * @param records 课程视图
     * @return 课程视图
     */
    private void fillIsPay(List<AppCourseRes> records) {
        // 填充当前用户是否已购课程
        Long accountId = SecurityUtils.getAccountId();
        if (accountId != null && !records.isEmpty()) {
            List<Long> courseIds = records.stream().map(AppCourseRes::getId).toList();
            List<Long> ownedIds = courseAccountRelationRepository.findOwnedCourseIds(accountId, courseIds);
            Set<Long> ownedSet = new HashSet<>(ownedIds);
            records.forEach(r -> {
                if (ownedSet.contains(r.getId())) {
                    r.setIsPay(CommonEnum.YesOrNo.YES);
                }
            });
        }
    }

    /**
     * 校验课程分类存在并回填分类名称快照
     *
     * @param req 课程请求, 校验通过后写入 categoryName 和 categoryNames
     */
    private void checkCategory(CourseReq req) {
        // 分类ID串逗号分隔, 兼容单分类和多分类场景
        ThrowsException.isNull(req.getCategoryId(), BaseErrorCode.PARAM, "课程分类主键不能为空");
        List<Long> categoryIdList = new ArrayList<>();
        for (String part : req.getCategoryId().split(",")) {
            categoryIdList.add(Long.valueOf(part.trim()));
        }

        List<String> categoryNames = new ArrayList<>();
        for (Long categoryId : categoryIdList) {
            CourseCategoryRes category = courseCategoryRepository.detail(categoryId, CourseCategoryRepository.COURSE_IDENTITIES);
            ThrowsException.isNull(category, BaseErrorCode.NODATA, "课程分类记录不存在");
            categoryNames.add(category.getCategoryName());
        }
        // 单分类时 categoryNames 保留列表，兼容返回格式
        req.setCategoryNames(categoryNames);
    }

    /**
     * 校验存在后更新启用状�?
     *
     * @param id        课程主键
     * @param isEnabled 启用状�?1-启用 0-禁用
     * @return 是否成功
     */
    private boolean updateEnabled(Long id, CommonEnum.YesOrNo isEnabled) {
        CourseRes exist = courseRepository.detail(id);
        ThrowsException.isNull(exist, BaseErrorCode.NODATA, "课程记录不存在");
        return courseRepository.updateEnabled(id, isEnabled);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseCategoryRes addCategory(CourseCategoryReq req) {
        ThrowsException.isTrue(courseCategoryRepository.existsByName(req.getCategoryName(), null, CourseCategoryRepository.COURSE_IDENTITIES),
                BaseErrorCode.EXIST_DATA, "分类名称");
        req.setId(null);
        req.setIsEnabled(CommonEnum.YesOrNo.YES);
        req.setCategoryCode(BusinessCodeUtil.generate(BusinessType.COURSE_CATEGORY));
        Long id = courseCategoryRepository.save(req);
        return courseCategoryRepository.detail(id, CourseCategoryRepository.COURSE_IDENTITIES);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseCategoryRes editCategory(CourseCategoryReq req) {
        ThrowsException.isNull(req.getId(), BaseErrorCode.PARAM, "分类主键不能为空");
        CourseCategoryRes exist = courseCategoryRepository.detail(req.getId(), CourseCategoryRepository.COURSE_IDENTITIES);
        ThrowsException.isNull(exist, BaseErrorCode.NODATA, "课程分类记录不存在");
        ThrowsException.isTrue(courseCategoryRepository.existsByName(req.getCategoryName(), req.getId(), CourseCategoryRepository.COURSE_IDENTITIES),
                BaseErrorCode.EXIST_DATA, "分类名称");
        req.setCategoryCode(exist.getCategoryCode());
        courseCategoryRepository.save(req);
        return courseCategoryRepository.detail(req.getId(), CourseCategoryRepository.COURSE_IDENTITIES);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean enableCategory(Long id) {
        return updateCategoryEnabled(id, CommonEnum.YesOrNo.YES);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean disableCategory(Long id) {
        return updateCategoryEnabled(id, CommonEnum.YesOrNo.NO);
    }

    @Override
    public CourseCategoryRes getCategoryById(Long id) {
        CourseCategoryRes res = courseCategoryRepository.detail(id, CourseCategoryRepository.COURSE_IDENTITIES);
        ThrowsException.isNull(res, BaseErrorCode.NODATA, "课程分类记录不存在");
        return res;
    }

    @Override
    public IPage<CourseCategoryRes> pageCategoryQuery(CourseCategoryQuery query) {
        return courseCategoryRepository.pageList(query);
    }

    @Override
    public List<CourseCategoryRes> listAllCategoryEnabled() {
        return courseCategoryRepository.listAllEnabled();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteCategory(Long id) {
        return batchDeleteCategory(Collections.singletonList(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchDeleteCategory(List<Long> idList) {
        ThrowsException.isTrue(idList == null || idList.isEmpty(), BaseErrorCode.PARAM, "分类主键列表");
        for (Long id : idList) {
            CourseCategoryRes exist = courseCategoryRepository.detail(id, CourseCategoryRepository.COURSE_IDENTITIES);
            ThrowsException.isNull(exist, BaseErrorCode.NODATA, "课程分类记录不存在");
            ThrowsException.isTrue(courseRepository.countByCategoryId(id) > 0,
                    BaseErrorCode.OPERATE_FAIL, "分类下存在课程, 不允许删除");
        }
        return courseCategoryRepository.delete(idList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean recoverCategory(Long id) {
        ThrowsException.isNull(id, BaseErrorCode.PARAM, "分类主键不能为空");
        return courseCategoryRepository.recover(id);
    }

    /**
     * 校验存在后更新启用状态
     *
     * @param id        分类主键
     * @param isEnabled 启用状态 1-启用 0-禁用
     * @return 是否成功
     */
    private boolean updateCategoryEnabled(Long id, CommonEnum.YesOrNo isEnabled) {
        CourseCategoryRes exist = courseCategoryRepository.detail(id, CourseCategoryRepository.COURSE_IDENTITIES);
        ThrowsException.isNull(exist, BaseErrorCode.NODATA, "课程分类记录不存在");
        return courseCategoryRepository.updateEnabled(id, isEnabled);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseChapterRes addChapter(CourseChapterReq req) {
        checkCourse(req.getCourseId());
        ThrowsException.isTrue(
                courseChapterRepository.existsChapterNum(req.getCourseId(), req.getChapterNum(), null),
                BaseErrorCode.EXIST_DATA, "该课程下同章节数的章节");
        req.setId(null);
        Long id = courseChapterRepository.save(req);
        refreshChapterStat(req.getCourseId());
        return courseChapterRepository.detail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseChapterRes editChapter(CourseChapterReq req) {
        ThrowsException.isNull(req.getId(), BaseErrorCode.PARAM, "章节主键不能为空");
        CourseChapterRes exist = courseChapterRepository.detail(req.getId());
        ThrowsException.isNull(exist, BaseErrorCode.NODATA, "课程章节记录不存在");
        checkCourse(req.getCourseId());
        ThrowsException.isTrue(
                courseChapterRepository.existsChapterNum(req.getCourseId(), req.getChapterNum(), req.getId()),
                BaseErrorCode.EXIST_DATA, "该课程下同章节数的章节");
        courseChapterRepository.save(req);
        refreshChapterStat(req.getCourseId());
        return courseChapterRepository.detail(req.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean enableChapter(Long id) {
        CourseChapterRes exist = getExist(id);
        return courseChapterRepository.updateEnabled(exist.getId(), CommonEnum.YesOrNo.YES);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean disableChapter(Long id) {
        CourseChapterRes exist = getExist(id);
        return courseChapterRepository.updateEnabled(exist.getId(), CommonEnum.YesOrNo.NO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean setFree(Long id) {
        CourseChapterRes exist = getExist(id);
        return courseChapterRepository.updateFree(exist.getId(), CommonEnum.YesOrNo.YES);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean setCharge(Long id) {
        CourseChapterRes exist = getExist(id);
        return courseChapterRepository.updateFree(exist.getId(), CommonEnum.YesOrNo.NO);
    }

    @Override
    public CourseChapterRes getChapterById(Long id) {
        CourseChapterRes res = getExist(id);
        courseChapterWatchRecordDomain.bufferWatch(res);
        return res;
    }

    @Override
    public IPage<CourseChapterRes> pageChapterQuery(CourseChapterQuery query) {
        return courseChapterRepository.pageList(query);
    }

    @Override
    public List<CourseChapterRes> listChapterByCourseNo(String courseNo) {
        ThrowsException.isBlank(courseNo, "课程编码不能为空");
        CourseRes course = courseRepository.getByCourseNo(courseNo);
        ThrowsException.isNull(course, BaseErrorCode.NODATA, "课程记录不存在");
        return courseChapterRepository.listByCourseId(course.getId());
    }

    @Override
    public Map<Long, CourseChapterStatRes> batchStatChapter(List<Long> courseIdList) {
        if (courseIdList == null || courseIdList.isEmpty()) {
            return new HashMap<>(0);
        }
        List<CourseChapterStatRes> statList = courseChapterRepository.batchStat(courseIdList);
        Map<Long, CourseChapterStatRes> statMap = new HashMap<>(statList.size());
        statList.forEach(item -> statMap.put(item.getCourseId(), item));
        return statMap;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteChapter(Long id) {
        return batchDeleteChapter(Collections.singletonList(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchDeleteChapter(List<Long> idList) {
        ThrowsException.isTrue(idList == null || idList.isEmpty(), BaseErrorCode.PARAM, "章节主键列表");
        List<Long> courseIdList = idList.stream().map(id -> getExist(id).getCourseId()).distinct().toList();
        boolean deleted = courseChapterRepository.delete(idList);
        courseIdList.forEach(this::refreshChapterStat);
        return deleted;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean recoverChapter(Long id) {
        ThrowsException.isNull(id, BaseErrorCode.PARAM, "章节主键不能为空");
        boolean recovered = courseChapterRepository.recover(id);
        CourseChapterRes chapter = courseChapterRepository.detail(id);
        if (chapter != null) {
            refreshChapterStat(chapter.getCourseId());
        }
        return recovered;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DistributedLock(key = "'coursePurchase:' + #req.userId + ':' + #req.courseId")
    public CoursePurchaseCreateRes createCoursePurchaseRecord(CoursePurchaseReq req) {
        log.info("创建课程购买记录, 请求参数: {}", req);
        ThrowsException.isTrue(req.getCourseId() == null || req.getUserId() == null,
                BaseErrorCode.PARAM, "课程ID和用户ID");
        ThrowsException.isTrue(req.getPayType() == null, BaseErrorCode.PARAM, "支付方式仅支持微信(1)和支付宝(2)");

        Long accountId = SecurityUtils.getAccountId();

        // 检查是否已购买
        boolean alreadyOwned = courseAccountRelationRepository.existsByCourseIdAndAccountId(req.getCourseId(), accountId);
        ThrowsException.isTrue(alreadyOwned, BaseErrorCode.REPEAT, "");

        CourseRes course = getById(req.getCourseId());
        Money sellPrice = course.getSellPrice();

        if (sellPrice.isZero()) {
            // 免费课: 直接写入拥有关系
            courseAccountRelationRepository.insert(course.getId(), accountId, course.getCourseNo(), SecurityUtils.getIdentity());
            addPurchaseCount(course.getId());
            log.info("免费课程购买成功, courseId={}", course.getId());
            return buildCreateRes(course.getTitle(), null, 0L, null, null);
        }

        // 付费课: 调用 finance Payment
        OrderPayCommand command = new OrderPayCommand();
        command.setConsumeType(EarningsEnum.ConsumeType.COURSE);
        command.setOrderAmount(sellPrice);
        command.setPayAmount(sellPrice);
        // orderInfo 落 JSON: 支付回调按 courseId/courseNum 解析并写入课程-用户拥有关系
        command.setOrderInfo(JSONUtil.createObj()
                .set("courseId", course.getId())
                .set("courseNum", course.getCourseNo())
                .set("courseTitle", course.getTitle())
                .toString());
        command.setGoodsInfo("课程购买");
        command.setAccountId(accountId);
        command.setAccountName(SecurityUtils.getUsername());
        command.setPayType(req.getPayType());

        PayResultDTO payResult = orderPayApi.orderPay(command);
        // 微信小程序返 payInfo、扫码返 qrCode, 二者都空才算支付创建失败
        ThrowsException.isTrue(payResult == null
                        || (StrUtil.isBlank(payResult.getQrCode()) && StrUtil.isBlank(payResult.getPayInfo())),
                BaseErrorCode.REMOTE, "创建支付订单");

        log.info("课程购买支付已发起, courseId={}, qrCode={}, payInfo={}",
                course.getId(), payResult.getQrCode(), payResult.getPayInfo());
        return buildCreateRes(course.getTitle(), req.getPayType().getCode(), sellPrice.getCent(),
                payResult.getQrCode(), payResult.getPayInfo());
    }

    @Override
    public IPage<UserPurchasedCourseRes> pageUserPurchasedCourse(UserPurchasedCoursePageReq req) {
        ThrowsException.isNull(req.getUserId(), BaseErrorCode.PARAM, "用户ID不能为空");

        // 从中间表查用户拥有的课程ID
        List<Long> ownedCourseIds = courseAccountRelationRepository.findAllOwnedCourseIds(req.getUserId());
        if (ownedCourseIds.isEmpty()) {
            return new Page<>(req.getPageNo(), req.getPageSize(), 0);
        }

        // 按课程标题/分类过滤
        List<Long> courseIdFilter = null;
        boolean needFilter = (req.getCourseTitle() != null && !req.getCourseTitle().isBlank())
                || req.getCategoryId() != null;
        if (needFilter) {
            courseIdFilter = courseRepository.listIdsByTitleAndCategory(req.getCourseTitle(), req.getCategoryId());
            if (courseIdFilter.isEmpty()) {
                return new Page<>(req.getPageNo(), req.getPageSize(), 0);
            }
            // 取交集
            ownedCourseIds.retainAll(courseIdFilter);
            if (ownedCourseIds.isEmpty()) {
                return new Page<>(req.getPageNo(), req.getPageSize(), 0);
            }
        }

        // 分页查课程 (从课程表取详细信息)
        // 这里简化处理: 不分页, 直接返回全部已购课程装配结果
        // TODO: 后续可优化为真正的分页查询
        List<UserPurchasedCourseRes> records = assemble(req.getUserId(), ownedCourseIds);
        Page<UserPurchasedCourseRes> result = new Page<>(req.getPageNo(), req.getPageSize(), records.size());
        result.setRecords(records);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void paySuccess(Long courseId, Long accountId, String courseNo, AccountEnum.Identity identity) {
        // 写入拥有关系(身份取支付单角色, 回调链路无登录态)
        courseAccountRelationRepository.insert(courseId, accountId, courseNo, identity);
        addPurchaseCount(courseId);
        log.info("课程购买成功, courseId={}, accountId={}, identity={}", courseId, accountId, identity);
    }

    /**
     * 装配已购课程列表 (课程/讲师/分类/观看统计)
     */
    private List<UserPurchasedCourseRes> assemble(Long userId, List<Long> courseIds) {
        if (courseIds == null || courseIds.isEmpty()) {
            return new ArrayList<>();
        }

        // 批量查观看统计
        List<CourseWatchStatisticRes> watchStatList =
                courseChapterWatchRecordRepository.batchStatWatchedChapter(userId, courseIds);
        Map<Long, Integer> watchMap = new HashMap<>(watchStatList.size());
        watchStatList.forEach(item -> watchMap.put(item.getCourseId(),
                item.getWatchedChapterCount() == null ? 0 : item.getWatchedChapterCount()));

        List<UserPurchasedCourseRes> list = new ArrayList<>(courseIds.size());
        for (Long courseId : courseIds) {
            UserPurchasedCourseRes res = new UserPurchasedCourseRes();
            res.setCourseId(courseId);
            res.setWatchCount(watchMap.getOrDefault(courseId, 0));
            fillCourseFields(res, courseId);
            list.add(res);
        }
        return list;
    }

    /**
     * 回填课程/讲师/分类字段, 课程视图缺失时(已删)静默跳过
     */
    private void fillCourseFields(UserPurchasedCourseRes res, Long courseId) {
        CourseRes course;
        try {
            course = getById(courseId);
        } catch (RuntimeException e) {
            return;
        }
        res.setLecturerId(course.getLecturerId());
        res.setCourseTitle(course.getTitle());
        res.setCategoryId(course.getCategoryId());
        res.setCoverImage(course.getCoverImage());
        res.setTotalDurationCentisecond(course.getTotalDurationCentisecond());
        res.setTotalDurationSeconds(course.getTotalDurationSeconds());
        res.setChapterCount(course.getChapterCount());
        res.setIntro(course.getIntro());
    }

    private CoursePurchaseCreateRes buildCreateRes(String courseTitle, Integer payType, Long payPrice, String qrCode, String payInfo) {
        CoursePurchaseCreateRes res = new CoursePurchaseCreateRes();
        res.setCourseTitle(courseTitle);
        res.setPayType(payType);
        res.setPayPrice(payPrice);
        res.setPayUrl(qrCode);
        res.setPayInfo(payInfo);
        return res;
    }

    /**
     * 取存在的章节, 不存在抛业务异常
     *
     * @param id 章节主键
     * @return 章节视图
     */
    private CourseChapterRes getExist(Long id) {
        CourseChapterRes exist = courseChapterRepository.detail(id);
        ThrowsException.isNull(exist, BaseErrorCode.NODATA, "课程章节记录不存在");
        return exist;
    }

    /**
     * 校验所属课程存�?
     *
     * @param courseId 课程主键
     */
    private void checkCourse(Long courseId) {
        ThrowsException.isNull(courseId, BaseErrorCode.PARAM, "课程主键不能为空");
        ThrowsException.isNull(courseRepository.detail(courseId), BaseErrorCode.NODATA, "课程记录不存在");
    }
}
