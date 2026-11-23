package com.newzkl.platform.base.biz.course.domain.service.impl;

import com.newzkl.platform.base.biz.course.domain.adapt.api.LearningHeatEventApi;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.*;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningCategoryContentQuery;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningContentQuery;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningCategoryContentRes;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningContentRes;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code LearningContentDomainImpl} 批量按分类查可见内容测试
 *
 * <p>覆盖入参校验/分类数截断/条数上下限/空分类保留/返回顺序, 纯 JUnit + Mockito 不启 Spring</p>
 *
 * @author noah
 */
@DisplayName("学习内容批量按分类查询")
class LearningContentDomainImplCategoryContentTest {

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

    private LearningCategoryContentQuery query(Long categoryId, Integer limit) {
        LearningCategoryContentQuery query = new LearningCategoryContentQuery();
        query.setCategoryId(categoryId);
        query.setLimit(limit);
        return query;
    }

    @Test
    @DisplayName("入参校验: 查询列表为空或分类主键为空报参数错误")
    void shouldRejectEmptyListAndNullCategoryId() {
        assertThrows(BusinessException.class, () -> domain.listCategoryVisibleContent(null));
        assertThrows(BusinessException.class, () -> domain.listCategoryVisibleContent(Collections.emptyList()));
        assertThrows(BusinessException.class, () -> domain.listCategoryVisibleContent(List.of(query(null, 4))));
    }

    @Test
    @DisplayName("分类数截断: 超过 20 个静默截断, 只查前 20 个")
    void shouldTruncateCategoryCountOverMax() {
        List<LearningCategoryContentQuery> queries = new ArrayList<>();
        for (long i = 1; i <= 25; i++) {
            queries.add(query(i, 4));
        }
        when(courseRepository.listVisible(any(LearningContentQuery.class), anyInt()))
                .thenReturn(Collections.emptyList());
        List<LearningCategoryContentRes> result = domain.listCategoryVisibleContent(queries);
        assertEquals(20, result.size());
        verify(courseRepository, times(20)).listVisible(any(LearningContentQuery.class), anyInt());
    }

    @Test
    @DisplayName("条数上下限: 为空取默认 10, 超过 20 截断为 20, 区间内原样透传")
    void shouldClampLimitToBounds() {
        when(courseRepository.listVisible(any(LearningContentQuery.class), anyInt()))
                .thenReturn(Collections.emptyList());
        domain.listCategoryVisibleContent(List.of(query(1L, null), query(2L, 50), query(3L, 5)));
        ArgumentCaptor<Integer> limitCaptor = ArgumentCaptor.forClass(Integer.class);
        verify(courseRepository, times(3)).listVisible(any(LearningContentQuery.class), limitCaptor.capture());
        assertEquals(List.of(10, 20, 5), limitCaptor.getAllValues());
    }

    @Test
    @DisplayName("返回顺序与空分类: 结果顺序与入参一致, 无可见内容分类保留空集合")
    void shouldKeepOrderAndKeepEmptyCategory() {
        when(courseRepository.listVisible(any(LearningContentQuery.class), anyInt()))
                .thenAnswer(invocation -> {
                    LearningContentQuery q = invocation.getArgument(0);
                    if (q.getCategoryIds().contains(1L)) {
                        LearningContentRes res = new LearningContentRes();
                        res.setId(11L);
                        return List.of(res);
                    }
                    return Collections.emptyList();
                });
        List<LearningCategoryContentRes> result =
                domain.listCategoryVisibleContent(List.of(query(2L, 4), query(1L, 4)));
        assertEquals(2, result.size());
        assertEquals(2L, result.get(0).getCategoryId());
        assertTrue(result.get(0).getContents().isEmpty());
        assertEquals(1L, result.get(1).getCategoryId());
        assertEquals(1, result.get(1).getContents().size());
        assertEquals(11L, result.get(1).getContents().get(0).getId());
    }

    @Test
    @DisplayName("集合契约: 每项 contents 永远非 null")
    void shouldNeverReturnNullContents() {
        when(courseRepository.listVisible(any(LearningContentQuery.class), anyInt())).thenReturn(null);
        List<LearningCategoryContentRes> result =
                domain.listCategoryVisibleContent(List.of(query(1L, 4)));
        assertNotNull(result.get(0).getContents());
    }
}
