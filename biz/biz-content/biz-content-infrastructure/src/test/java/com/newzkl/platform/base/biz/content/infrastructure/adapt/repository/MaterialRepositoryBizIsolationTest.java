package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.biz.content.infrastructure.dao.MaterialDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialDO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 素材地址去重的业务隔离回归
 */
class MaterialRepositoryBizIsolationTest {

    @Test
    void ordinaryDuplicateLookupExcludesBusinessMaterials() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"), MaterialDO.class);
        MaterialDAO dao = dao();
        MaterialQuery query = new MaterialQuery();
        query.setAccountId(7L);
        query.setIsNormal(true);
        query.setUrls(List.of("same.mp4"));

        new MaterialRepositoryImpl(dao).list(query);

        assertThat(capturedQuery(dao).getSqlSegment()).contains("biz_type IS NULL");
    }

    @Test
    void businessDuplicateLookupCarriesExactBizType() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"), MaterialDO.class);
        MaterialDAO dao = dao();
        MaterialQuery query = new MaterialQuery();
        query.setAccountId(7L);
        query.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        query.setUrls(List.of("same.mp4"));

        new MaterialRepositoryImpl(dao).list(query);

        ArgumentCaptor<MaterialQuery> captured = ArgumentCaptor.forClass(MaterialQuery.class);
        verify(dao).getLw(captured.capture());
        assertThat(captured.getValue().getAccountId()).isEqualTo(7L);
        assertThat(captured.getValue().getBizType()).isEqualTo(MaterialEnum.BizType.SPU_VIDEO);
        assertThat(captured.getValue().getUrls()).containsExactly("same.mp4");
        assertThat(capturedQuery(dao).getSqlSegment()).doesNotContain("biz_type IS NULL");
    }

    private MaterialDAO dao() {
        MaterialDAO dao = mock(MaterialDAO.class);
        when(dao.getLw(any())).thenCallRealMethod();
        when(dao.selectList(any(Wrapper.class))).thenReturn(List.of());
        return dao;
    }

    private Wrapper<MaterialDO> capturedQuery(MaterialDAO dao) {
        ArgumentCaptor<Wrapper<MaterialDO>> captured = ArgumentCaptor.forClass(Wrapper.class);
        verify(dao).selectList(captured.capture());
        return captured.getValue();
    }
}
