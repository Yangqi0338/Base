package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.newzkl.platform.base.biz.content.infrastructure.dao.MaterialDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialDO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

/**
 * 素材地址去重的业务隔离回归
 */
class MaterialRepositoryBizIsolationTest {

    @Test
    void ordinaryDuplicateLookupExcludesBusinessMaterials() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"), MaterialDO.class);
        MaterialDAO dao = mock(MaterialDAO.class);
        BaseLambdaQueryWrapper<MaterialDO> wrapper = new BaseLambdaQueryWrapper<>();
        when(dao.getLw(any())).thenReturn(wrapper);
        when(dao.selectList(wrapper)).thenReturn(List.of());

        new MaterialRepositoryImpl(dao).existsUrls(7L, null, List.of("same.mp4"));

        assertThat(wrapper.getSqlSegment()).contains("biz_type IS NULL");
    }

    @Test
    void businessDuplicateLookupCarriesExactBizType() {
        MaterialDAO dao = mock(MaterialDAO.class);
        BaseLambdaQueryWrapper<MaterialDO> wrapper = new BaseLambdaQueryWrapper<>();
        when(dao.getLw(any())).thenReturn(wrapper);
        when(dao.selectList(wrapper)).thenReturn(List.of());

        new MaterialRepositoryImpl(dao).existsUrls(7L, MaterialEnum.BizType.SPU_VIDEO, List.of("same.mp4"));

        ArgumentCaptor<MaterialQuery> query = ArgumentCaptor.forClass(MaterialQuery.class);
        verify(dao).getLw(query.capture());
        assertThat(query.getValue().getAccountId()).isEqualTo(7L);
        assertThat(query.getValue().getBizType()).isEqualTo(MaterialEnum.BizType.SPU_VIDEO);
        assertThat(query.getValue().getUrls()).containsExactly("same.mp4");
        assertThat(wrapper.getSqlSegment()).doesNotContain("biz_type IS NULL");
    }

    @Test
    void concurrentUrlRecoveryRetainsCurrentReadLock() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"), MaterialDO.class);
        MaterialDAO dao = mock(MaterialDAO.class);
        when(dao.selectList(any(Wrapper.class))).thenReturn(List.of());

        new MaterialRepositoryImpl(dao).findByUrlForUpdate(7L, MaterialEnum.BizType.SPU_VIDEO, "same.mp4");

        ArgumentCaptor<Wrapper<MaterialDO>> query = ArgumentCaptor.forClass(Wrapper.class);
        verify(dao).selectList(query.capture());
        assertThat(query.getValue().getSqlSegment()).contains("account_id", "biz_type", "url")
                .endsWith("FOR UPDATE");
    }
}
