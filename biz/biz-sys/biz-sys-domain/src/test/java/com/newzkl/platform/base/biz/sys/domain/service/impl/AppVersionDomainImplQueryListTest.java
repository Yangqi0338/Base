package com.newzkl.platform.base.biz.sys.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.sys.domain.adapt.repository.AppVersionRepository;
import com.newzkl.platform.base.biz.sys.model.appversion.query.AppVersionQuery;
import com.newzkl.platform.base.biz.sys.model.appversion.vo.AppVersionVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * app 版本列表查询领域服务单元测试 (仓储端口 mock)
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("app 版本列表查询")
class AppVersionDomainImplQueryListTest {

    @Mock
    private AppVersionRepository appVersionRepository;

    @InjectMocks
    private AppVersionDomainImpl appVersionDomain;

    /**
     * 构造分页查询
     *
     * @return 查询对象
     */
    private AppVersionQuery query() {
        AppVersionQuery query = new AppVersionQuery();
        query.setPageNo(1);
        query.setPageSize(10);
        return query;
    }

    @Test
    @DisplayName("appCode 与 appName 都未传: 直接返回空分页, 不查库")
    void noFilter_shouldReturnEmptyPageWithoutQuery() {
        Page<AppVersionVO> page = appVersionDomain.queryAppVersionList(query());

        assertThat(page.getRecords()).isEmpty();
        assertThat(page.getTotal()).isZero();
        assertThat(page.getCurrent()).isEqualTo(1);
        assertThat(page.getSize()).isEqualTo(10);
        verify(appVersionRepository, never()).queryAppVersionList(any());
    }

    @Test
    @DisplayName("appCode 与 appName 都是空白串: 视为未传, 返回空分页")
    void blankFilters_shouldReturnEmptyPage() {
        AppVersionQuery query = query();
        query.setAppCode(" ");
        query.setAppName("");

        Page<AppVersionVO> page = appVersionDomain.queryAppVersionList(query);

        assertThat(page.getRecords()).isEmpty();
        assertThat(page.getTotal()).isZero();
        verify(appVersionRepository, never()).queryAppVersionList(any());
    }

    @Test
    @DisplayName("只传 appCode: 按条件查库")
    void appCodeOnly_shouldDelegateToRepository() {
        AppVersionQuery query = query();
        query.setAppCode("scm");
        Page<AppVersionVO> stored = new Page<>(1, 10, 1);
        AppVersionVO appVersion = new AppVersionVO();
        appVersion.setAppCode("scm");
        stored.setRecords(List.of(appVersion));
        when(appVersionRepository.queryAppVersionList(query)).thenReturn(stored);

        Page<AppVersionVO> page = appVersionDomain.queryAppVersionList(query);

        assertThat(page).isSameAs(stored);
        verify(appVersionRepository).queryAppVersionList(query);
    }

    @Test
    @DisplayName("只传 appName: 按条件查库")
    void appNameOnly_shouldDelegateToRepository() {
        AppVersionQuery query = query();
        query.setAppName("SCM");
        Page<AppVersionVO> stored = new Page<>(1, 10, 0);
        when(appVersionRepository.queryAppVersionList(query)).thenReturn(stored);

        Page<AppVersionVO> page = appVersionDomain.queryAppVersionList(query);

        assertThat(page).isSameAs(stored);
        verify(appVersionRepository).queryAppVersionList(query);
    }
}
