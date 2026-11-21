package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.PackagePurchaseRecordDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.PackagePurchaseRecordDO;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PackagePurchaseRecordVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.type.TypeHandler;
import org.dromara.mpe.autofill.annotation.handler.CustomJacksonTypeHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 套餐购买记录仓储测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("套餐购买记录仓储")
class PackagePurchaseRecordRepositoryImplTest {

    @Mock
    private PackagePurchaseRecordDAO packagePurchaseRecordDAO;

    @InjectMocks
    private PackagePurchaseRecordRepositoryImpl packagePurchaseRecordRepository;

    @SuppressWarnings({"unchecked", "rawtypes"})
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        TypeHandler<ExecutorDTO> executorHandler = (TypeHandler) new CustomJacksonTypeHandler(ExecutorDTO.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, executorHandler);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), PackagePurchaseRecordDO.class);
    }

    @Test
    @DisplayName("套餐ID为空时返回 0 且不查库")
    void shouldSkipEmptyPackageIds() {
        assertEquals(0L, packagePurchaseRecordRepository.countPurchased(1L, PurseEnum.User.SUPPLIER, List.of()));

        verify(packagePurchaseRecordDAO, never()).selectCount(any());
    }

    @Test
    @DisplayName("统计按账号、客户类型、套餐与状态过滤")
    void shouldCountWithAccountAndStateFilter() {
        when(packagePurchaseRecordDAO.selectCount(any())).thenReturn(2L);

        long count = packagePurchaseRecordRepository.countPurchased(90001L, PurseEnum.User.SUPPLIER,
                List.of(100L, 200L));

        assertEquals(2L, count);
        ArgumentCaptor<Wrapper<PackagePurchaseRecordDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(packagePurchaseRecordDAO).selectCount(captor.capture());
        BaseLambdaQueryWrapper<PackagePurchaseRecordDO> wrapper =
                (BaseLambdaQueryWrapper<PackagePurchaseRecordDO>) captor.getValue();
        String whereSql = wrapper.getTargetSql();
        assertTrue(whereSql.contains("account_id"));
        assertTrue(whereSql.contains("account_type"));
        assertTrue(whereSql.contains("package_id"));
        assertTrue(whereSql.contains("state"));
    }

    @Test
    @DisplayName("写入记录时落调用方指定的状态与快照字段")
    void shouldSaveRecordWithState() {
        PackagePurchaseRecordReq req = new PackagePurchaseRecordReq();
        req.setPackageId(100L);
        req.setPackageName("商品位套餐");
        req.setPackageType(PackageEnum.Type.SEAT);
        req.setAccountId(90001L);
        req.setAccountType(PurseEnum.User.SUPPLIER);
        req.setNickname("供应商甲");
        req.setPurchasePrice(Money.of(10000L));
        req.setPurchaseNo("PN-1");

        packagePurchaseRecordRepository.save(req, PaymentEnum.PayState.PENDING);

        ArgumentCaptor<PackagePurchaseRecordDO> captor = ArgumentCaptor.forClass(PackagePurchaseRecordDO.class);
        verify(packagePurchaseRecordDAO).insert(captor.capture());
        PackagePurchaseRecordDO record = captor.getValue();
        assertEquals(PaymentEnum.PayState.PENDING, record.getState());
        assertEquals(100L, record.getPackageId());
        assertEquals("商品位套餐", record.getPackageName());
        assertEquals(PackageEnum.Type.SEAT, record.getPackageType());
        assertEquals(90001L, record.getAccountId());
        assertEquals(PurseEnum.User.SUPPLIER, record.getAccountType());
        assertEquals("供应商甲", record.getNickname());
        assertEquals(Money.of(10000L), record.getPurchasePrice());
        assertEquals("PN-1", record.getPurchaseNo());
    }

    @Test
    @DisplayName("确认与关闭透传更新行数并支持重复调用")
    void shouldReturnUpdateRowsOfConfirmAndClose() {
        when(packagePurchaseRecordDAO.confirm("PN-1")).thenReturn(1, 0);
        when(packagePurchaseRecordDAO.close("PN-2")).thenReturn(1, 0);

        assertEquals(1, packagePurchaseRecordRepository.confirm("PN-1"));
        assertEquals(0, packagePurchaseRecordRepository.confirm("PN-1"));
        assertEquals(1, packagePurchaseRecordRepository.close("PN-2"));
        assertEquals(0, packagePurchaseRecordRepository.close("PN-2"));
    }

    @Test
    @DisplayName("分页结果转换为购买记录出参")
    void shouldTransferPageToVO() {
        PackagePurchaseRecordQuery query = new PackagePurchaseRecordQuery();
        when(packagePurchaseRecordDAO.getLw(query))
                .thenReturn(new BaseLambdaQueryWrapper<>(PackagePurchaseRecordDO.class));
        PackagePurchaseRecordDO record = new PackagePurchaseRecordDO();
        record.setId(1L);
        record.setPackageId(100L);
        record.setPackageType(PackageEnum.Type.SEAT);
        record.setState(PaymentEnum.PayState.SUCCESS);
        Page<PackagePurchaseRecordDO> page = new Page<>(1, 10);
        page.setRecords(List.of(record));
        when(packagePurchaseRecordDAO.selectPage(any(), any())).thenReturn(page);

        Page<PackagePurchaseRecordVO> result = packagePurchaseRecordRepository.queryPage(query);

        assertEquals(1, result.getRecords().size());
        assertEquals(100L, result.getRecords().get(0).getPackageId());
        assertEquals(PackageEnum.Type.SEAT, result.getRecords().get(0).getPackageType());
    }
}
