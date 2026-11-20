package com.newzkl.platform.base.biz.account.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.account.infrastructure.entity.LevelDO;
import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.vo.ConditionVO;
import com.newzkl.platform.base.biz.account.model.level.vo.PermissionVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

/**
 * 等级查询条件测试
 *
 * <p>只验证查询包装器拼装, 不连数据库
 *
 * @author KC
 */
@DisplayName("等级查询条件")
class AccountLevelDAOTest {

    /**
     * 初始化实体表信息, 供 Lambda 列名解析使用
     */
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(PermissionVO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ConditionVO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, LevelDO.class);
    }

    @Test
    @DisplayName("按端、权益场景、启用状态过滤并按级别升序")
    void shouldFilterByClientPlanTypeAndEnable() {
        AccountLevelDAO levelDAO = mock(AccountLevelDAO.class, CALLS_REAL_METHODS);
        LevelQuery query = new LevelQuery();
        query.setType(AccountEnum.Client.SUPPLIER);
        query.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
        query.setEnable(CommonEnum.YesOrNo.NO);

        BaseLambdaQueryWrapper<LevelDO> wrapper = levelDAO.getLw(query);
        String sql = wrapper.getSqlSegment().toUpperCase(Locale.ROOT);

        assertTrue(sql.contains("TYPE"), "必须按端过滤");
        assertTrue(sql.contains("PLAN_TYPE"), "必须按权益场景过滤");
        assertTrue(sql.contains("ENABLE"), "必须按启用状态过滤");
        assertTrue(sql.contains("ORDER BY VALUE ASC"), "必须按级别升序");
    }
}
