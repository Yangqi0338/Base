package com.newzkl.platform.base.biz.market.infrastructure.dao;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.biz.market.infrastructure.entity.VirtualPackageDO;
import com.newzkl.platform.base.biz.market.model.query.market.VirtualPackageQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.mpe.autofill.annotation.handler.CustomJacksonTypeHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

/**
 * 通用套餐查询排序测试
 *
 * <p>只校验 {@code getLw} 拼出的排序片段, 不连库; 锁定展示排序值越大越靠前,
 * 同排序值按创建时间倒序, 再按主键倒序兜底</p>
 */
@DisplayName("通用套餐查询排序")
class VirtualPackageDAOSortTest {

    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, CustomJacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), VirtualPackageDO.class);
    }

    @Test
    @DisplayName("默认排序: 排序值倒序, 创建时间倒序, 主键倒序兜底")
    void defaultSort_shouldOrderBySortAndCreateTimeDesc() {
        VirtualPackageDAO dao = mock(VirtualPackageDAO.class, CALLS_REAL_METHODS);

        String sql = dao.getLw(new VirtualPackageQuery()).getCustomSqlSegment().toLowerCase();
        String order = StrUtil.subAfter(sql, "order by", false).trim();

        assertTrue(order.contains("sort desc"), "排序值应倒序, 实际: " + sql);
        assertTrue(order.contains("create_time desc"), "创建时间应倒序, 实际: " + sql);
        assertTrue(order.contains("id desc"), "主键应倒序兜底, 实际: " + sql);
        assertTrue(order.indexOf("sort desc") < order.indexOf("create_time desc"),
                "排序值应优先于创建时间, 实际: " + sql);
        assertTrue(order.indexOf("create_time desc") < order.indexOf("id desc"),
                "创建时间应优先于主键, 实际: " + sql);
        assertFalse(order.contains("sort asc"), "排序值不应升序, 实际: " + sql);
    }
}
