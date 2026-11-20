package com.newzkl.platform.base.biz.sys.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.sys.infrastructure.dao.AppVersionDAO;
import com.newzkl.platform.base.biz.sys.infrastructure.entity.AppVersionDO;
import com.newzkl.platform.base.biz.sys.model.appversion.query.AppVersionQuery;
import com.newzkl.platform.base.biz.sys.model.appversion.vo.AppVersionVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * app 版本仓储实现单元测试 (DAO mock, 不连库)
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("app 版本仓储")
class AppVersionRepositoryImplTest {

    @Mock
    private AppVersionDAO appVersionDAO;

    @InjectMocks
    private AppVersionRepositoryImpl appVersionRepository;

    @Test
    @DisplayName("列表: 返回 logo 字段")
    void queryList_shouldReturnLogo() {
        AppVersionDO appVersionDO = new AppVersionDO();
        appVersionDO.setId(1L);
        appVersionDO.setAppCode("scm");
        appVersionDO.setLogo("https://cdn.example.com/logo.png");
        Page<AppVersionDO> stored = new Page<>(1, 10, 1);
        stored.setRecords(List.of(appVersionDO));
        when(appVersionDAO.selectPage(any(), any())).thenReturn(stored);

        AppVersionQuery query = new AppVersionQuery();
        query.setPageNo(1);
        query.setPageSize(10);

        Page<AppVersionVO> page = appVersionRepository.queryAppVersionList(query);

        assertThat(page.getRecords()).hasSize(1);
        assertThat(page.getRecords().get(0).getLogo()).isEqualTo("https://cdn.example.com/logo.png");
    }

    @Test
    @DisplayName("保存: logo 写入数据对象")
    void save_shouldTransferLogo() {
        AppVersionVO appVersion = new AppVersionVO();
        appVersion.setAppCode("scm");
        appVersion.setLogo("https://cdn.example.com/logo.png");

        appVersionRepository.saveAppVersion(appVersion);

        ArgumentCaptor<AppVersionDO> captor = ArgumentCaptor.forClass(AppVersionDO.class);
        verify(appVersionDAO).insertOrUpdate(captor.capture());
        assertThat(captor.getValue().getLogo()).isEqualTo("https://cdn.example.com/logo.png");
    }
}
