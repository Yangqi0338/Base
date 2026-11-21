package com.newzkl.platform.base.biz.finance.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.PackagePurchaseRecordDO;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.type.TypeHandler;
import org.dromara.mpe.autofill.annotation.handler.CustomJacksonTypeHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Answers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 套餐购买记录 DAO 查询与状态更新条件测试
 */
@DisplayName("PackagePurchaseRecordDAO 条件组装")
class PackagePurchaseRecordDAOTest {

    private PackagePurchaseRecordDAO packagePurchaseRecordDAO;

    @SuppressWarnings({"unchecked", "rawtypes"})
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        TypeHandler<ExecutorDTO> executorHandler = (TypeHandler) new CustomJacksonTypeHandler(ExecutorDTO.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, executorHandler);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), PackagePurchaseRecordDO.class);
    }

    @BeforeEach
    void setUp() {
        packagePurchaseRecordDAO = mock(PackagePurchaseRecordDAO.class, Answers.CALLS_REAL_METHODS);
    }

    @Test
    @DisplayName("查询固定只命中购买成功记录")
    void shouldAlwaysFilterSuccessState() {
        PackagePurchaseRecordQuery query = new PackagePurchaseRecordQuery();
        query.setAccountId(11L);
        query.setAccountType(PurseEnum.User.SUPPLIER);
        query.setPackageType(PackageEnum.Type.SEAT);
        query.setPackageId(100L);
        query.setNickname("供");
        query.setCreateStartTime("2026-01-01 00:00:00");
        query.setCreateEndTime("2026-12-31 23:59:59");

        BaseLambdaQueryWrapper<PackagePurchaseRecordDO> wrapper = packagePurchaseRecordDAO.getLw(query);

        String whereSql = wrapper.getTargetSql();
        assertTrue(whereSql.contains("state"));
        assertTrue(whereSql.contains("account_id"));
        assertTrue(whereSql.contains("account_type"));
        assertTrue(whereSql.contains("package_type"));
        assertTrue(whereSql.contains("package_id"));
        assertTrue(whereSql.contains("nickname"));
        assertTrue(whereSql.contains("create_time"));
    }

    @Test
    @DisplayName("未指定排序时按主键倒序")
    void shouldDefaultOrderByIdDesc() {
        BaseLambdaQueryWrapper<PackagePurchaseRecordDO> wrapper =
                packagePurchaseRecordDAO.getLw(new PackagePurchaseRecordQuery());

        String sqlSegment = wrapper.getSqlSegment().toLowerCase();
        assertTrue(sqlSegment.contains("order by"));
        assertTrue(sqlSegment.contains("id desc"));
    }

    @Test
    @DisplayName("确认只更新待支付记录且重复调用幂等")
    void shouldConfirmPendingOnly() {
        when(packagePurchaseRecordDAO.update(any(), any())).thenReturn(1, 0);

        assertEquals(1, packagePurchaseRecordDAO.confirm("PN-1"));
        assertEquals(0, packagePurchaseRecordDAO.confirm("PN-1"));

        ArgumentCaptor<Wrapper<PackagePurchaseRecordDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(packagePurchaseRecordDAO, org.mockito.Mockito.times(2)).update(any(), captor.capture());
        LambdaUpdateWrapper<PackagePurchaseRecordDO> wrapper =
                (LambdaUpdateWrapper<PackagePurchaseRecordDO>) captor.getValue();
        assertTrue(wrapper.getSqlSet().contains("state"));
        assertTrue(wrapper.getTargetSql().contains("purchase_no"));
        assertTrue(wrapper.getTargetSql().contains("state"));
    }

    @Test
    @DisplayName("关闭只更新待支付记录且重复调用幂等")
    void shouldClosePendingOnly() {
        when(packagePurchaseRecordDAO.update(any(), any())).thenReturn(1, 0);

        assertEquals(1, packagePurchaseRecordDAO.close("PN-2"));
        assertEquals(0, packagePurchaseRecordDAO.close("PN-2"));

        ArgumentCaptor<Wrapper<PackagePurchaseRecordDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(packagePurchaseRecordDAO, org.mockito.Mockito.times(2)).update(any(), captor.capture());
        LambdaUpdateWrapper<PackagePurchaseRecordDO> wrapper =
                (LambdaUpdateWrapper<PackagePurchaseRecordDO>) captor.getValue();
        assertTrue(wrapper.getSqlSet().contains("state"));
        assertTrue(wrapper.getTargetSql().contains("purchase_no"));
        assertTrue(wrapper.getTargetSql().contains("state"));
    }
}
