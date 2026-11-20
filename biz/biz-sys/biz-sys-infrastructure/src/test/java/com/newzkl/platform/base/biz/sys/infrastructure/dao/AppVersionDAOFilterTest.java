package com.newzkl.platform.base.biz.sys.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.sys.infrastructure.entity.AppVersionDO;
import com.newzkl.platform.base.biz.sys.model.appversion.query.AppVersionQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

/**
 * app 版本列表查询条件测试
 *
 * <p>只校验 {@link AppVersionDAO#getLw} 拼出的 SQL 片段, 不连数据库</p>
 *
 * @author KC
 */
@DisplayName("app 版本列表查询条件")
class AppVersionDAOFilterTest {

    /**
     * Lambda 条件解析列名依赖 MP 的 TableInfo 缓存, 纯单测下手工初始化一次 (不连库)
     */
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        // executor 为 @JsonSerializable JSON 列, 生产侧由 mpe 注入 JacksonTypeHandler, 单测显式注册
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), AppVersionDO.class);
    }

    /**
     * 只跑接口 default 方法, 抽象 Mapper 方法由 Mockito 兜住
     *
     * @return DAO 代理
     */
    private AppVersionDAO dao() {
        return mock(AppVersionDAO.class, CALLS_REAL_METHODS);
    }

    /**
     * 取小写 SQL 条件片段
     *
     * @param query 查询条件
     * @return 小写 SQL
     */
    private String sql(AppVersionQuery query) {
        BaseLambdaQueryWrapper<AppVersionDO> wrapper = dao().getLw(query);
        return wrapper.getSqlSegment().toLowerCase(Locale.ROOT);
    }

    @Test
    @DisplayName("传入 appCode: 按 app_code 过滤")
    void appCode_shouldFilterByAppCode() {
        AppVersionQuery query = new AppVersionQuery();
        query.setAppCode("scm");

        assertTrue(sql(query).contains("app_code"), "传入 appCode 应拼 app_code 条件");
    }

    @Test
    @DisplayName("未传 appCode: 不拼 app_code 条件")
    void withoutAppCode_shouldNotFilterByAppCode() {
        assertFalse(sql(new AppVersionQuery()).contains("app_code"), "未传 appCode 不应拼条件");
    }

    @Test
    @DisplayName("appCode 与 appName 同传: 两个条件都拼")
    void appCodeAndAppName_shouldFilterByBoth() {
        AppVersionQuery query = new AppVersionQuery();
        query.setAppCode("scm");
        query.setAppName("SCM");

        String sql = sql(query);

        assertTrue(sql.contains("app_code"), "应拼 app_code 条件");
        assertTrue(sql.contains("app_name"), "应拼 app_name 条件");
    }
}
