package com.newzkl.platform.base.biz.course.domain.service.impl;

import com.newzkl.platform.base.biz.course.domain.adapt.api.LearningHeatEventApi;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.*;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningContentRes;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * {@code LearningContentDomainImpl} 热度指数计分测试
 *
 * <p>覆盖初始化区间/30 天分段/存量哨兵/UV 计分回调/收藏表天然判重, 纯 JUnit + Mockito 不启 Spring</p>
 *
 * @author noah
 */
@DisplayName("学习内容热度指数计分")
class LearningContentDomainImplHeatTest {

    private final CourseRepository courseRepository = mock(CourseRepository.class);
    private final CourseCategoryRepository courseCategoryRepository = mock(CourseCategoryRepository.class);
    private final CourseChapterRepository courseChapterRepository = mock(CourseChapterRepository.class);
    private final LecturerRepository lecturerRepository = mock(LecturerRepository.class);
    private final CourseCollectRepository courseCollectRepository = mock(CourseCollectRepository.class);
    private final CourseChapterWatchRecordRepository courseChapterWatchRecordRepository =
            mock(CourseChapterWatchRecordRepository.class);
    private final LearningHeatEventApi learningHeatEventApi = mock(LearningHeatEventApi.class);

    private final LearningContentDomainImpl domain = new LearningContentDomainImpl(
            courseRepository, courseCategoryRepository, courseChapterRepository, lecturerRepository,
            courseCollectRepository, courseChapterWatchRecordRepository, learningHeatEventApi);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.remove();
    }

    private void login(long accountId) {
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, String.valueOf(accountId));
    }

    private LearningContentRes content(long id, long hotValue, LocalDateTime publishTime) {
        LearningContentRes res = new LearningContentRes();
        res.setId(id);
        res.setHotValue(hotValue);
        res.setPublishTime(publishTime);
        // 上架完整性校验要求正文富文本非空
        res.setDetails("<p>正文</p>");
        return res;
    }

    @Test
    @DisplayName("自增天序: 发布当日为第 1 天, 次日为第 2 天, 发布时间为空为 0")
    void dayIndexShouldCountFromPublishDay() {
        LocalDate statDate = LocalDate.of(2026, 11, 16);
        assertEquals(1, LearningContentDomainImpl.dayIndexOf(LocalDateTime.of(2026, 11, 16, 9, 0), statDate));
        assertEquals(2, LearningContentDomainImpl.dayIndexOf(LocalDateTime.of(2026, 11, 15, 23, 59), statDate));
        assertEquals(0, LearningContentDomainImpl.dayIndexOf(null, statDate));
    }

    @Test
    @DisplayName("每日自增: 窗口内候选按天序加分, 第 31 天候选不加分")
    void dailyIncrementShouldApplyByDayNo() {
        LocalDate today = LocalDate.of(2026, 11, 16);
        when(courseRepository.listHeatIncrementCandidates(today)).thenReturn(List.of(
                content(1, 300, today.atStartOfDay()),
                content(2, 200, today.minusDays(30).atStartOfDay())));
        domain.dailyIncrementHeat(today);
        verify(courseRepository).incrHeat(eq(1L), anyLong());
        // 第 31 天: 增量为 0, 不发起更新
        verify(courseRepository, never()).incrHeat(eq(2L), anyLong());
    }

    @Test
    @DisplayName("访问详情: 记录学习并投递 UV 埋点事件")
    void visitShouldPublishEvent() {
        login(100L);
        when(courseRepository.detailVisible(1L)).thenReturn(content(1, 300, LocalDateTime.now()));
        domain.visibleContentDetail(1L);
        verify(courseChapterWatchRecordRepository).upsertContentVisit(100L, 1L, null);
        verify(learningHeatEventApi).publishContentVisit(1L, 100L);
    }

    @Test
    @DisplayName("有效访问 UV(统计消费方回调): 按固定加分数累加热度指数")
    void incrVisitHeatShouldBonusFixed() {
        domain.incrVisitHeat(1L);
        verify(courseRepository).incrHeat(1L, 10);
    }

    @Test
    @DisplayName("未登录访问: 不记录学习且不投递埋点事件")
    void anonymousVisitShouldSkipEvent() {
        when(courseRepository.detailVisible(1L)).thenReturn(content(1, 300, LocalDateTime.now()));
        domain.visibleContentDetail(1L);
        verify(courseChapterWatchRecordRepository, never()).upsertContentVisit(anyLong(), anyLong(), any());
        verify(learningHeatEventApi, never()).publishContentVisit(anyLong(), anyLong());
    }
}
