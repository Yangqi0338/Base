package com.newzkl.platform.base.biz.account.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.account.infrastructure.entity.InviteTreeDO;
import com.newzkl.platform.base.biz.account.model.invitetree.req.InviteTreeQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

/**
 * 邀请树查询条件组装测试
 *
 * <p>断言以现行 getLw 实际生成的 SQL 片段为准(吸取 FB-010 断言漂移教训, 只断言列名与
 * 操作符存在, 不断言参数占位符编号)</p>
 *
 * @author noah
 */
class InviteTreeDAOLwTest {

    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, "test"), InviteTreeDO.class);
    }

    @Test
    void lwFiltersByAncestorDepthRangeAndEnable() {
        InviteTreeQuery query = new InviteTreeQuery();
        query.setAncestorId(100L);
        query.setMinDepth(1);
        query.setMaxDepth(4);
        query.setEnable(CommonEnum.YesOrNo.YES);

        BaseLambdaQueryWrapper<InviteTreeDO> wrapper =
                mock(InviteTreeDAO.class, CALLS_REAL_METHODS).getLw(query);
        String sql = wrapper.getSqlSegment().toLowerCase(Locale.ROOT);

        assertTrue(sql.contains("ancestor_id") && sql.contains("="), "应按祖先账号过滤, 实际: " + sql);
        assertTrue(sql.contains("depth") && sql.contains(">="), "应有深度下限过滤, 实际: " + sql);
        assertTrue(sql.contains("depth") && sql.contains("<="), "应有深度上限过滤, 实际: " + sql);
        assertTrue(sql.contains("enable") && sql.contains("="), "应按启用状态过滤, 实际: " + sql);
    }

    @Test
    void lwSkipsBlankConditions() {
        InviteTreeQuery query = new InviteTreeQuery();

        BaseLambdaQueryWrapper<InviteTreeDO> wrapper =
                mock(InviteTreeDAO.class, CALLS_REAL_METHODS).getLw(query);
        String sql = wrapper.getSqlSegment().toLowerCase(Locale.ROOT);

        assertTrue(!sql.contains("ancestor_id"), "空条件不参与过滤, 实际: " + sql);
        assertTrue(!sql.contains("depth"), "空条件不参与过滤, 实际: " + sql);
    }
}
