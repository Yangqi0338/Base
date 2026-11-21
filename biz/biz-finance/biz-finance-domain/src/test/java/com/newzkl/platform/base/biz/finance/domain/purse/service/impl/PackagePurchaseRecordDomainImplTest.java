package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.PackagePurchaseRecordRepository;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PackagePurchaseRecordVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 套餐购买记录领域服务测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("套餐购买记录领域服务")
class PackagePurchaseRecordDomainImplTest {

    @Mock
    private PackagePurchaseRecordRepository packagePurchaseRecordRepository;

    @InjectMocks
    private PackagePurchaseRecordDomainImpl packagePurchaseRecordDomain;

    @Test
    @DisplayName("预占写入待支付记录")
    void shouldReservePendingRecord() {
        PackagePurchaseRecordReq req = new PackagePurchaseRecordReq();
        req.setPurchaseNo("PN-1");

        packagePurchaseRecordDomain.reserve(req);

        verify(packagePurchaseRecordRepository).save(req, PaymentEnum.PayState.PENDING);
    }

    @Test
    @DisplayName("免费与余额购买写入成功记录")
    void shouldRecordSuccessDirectly() {
        PackagePurchaseRecordReq req = new PackagePurchaseRecordReq();
        req.setPurchaseNo("PN-2");

        packagePurchaseRecordDomain.recordSuccess(req);

        verify(packagePurchaseRecordRepository).save(req, PaymentEnum.PayState.SUCCESS);
    }

    @Test
    @DisplayName("回调按购买单号确认记录")
    void shouldConfirmByPurchaseNo() {
        when(packagePurchaseRecordRepository.confirm("PN-3")).thenReturn(1);

        packagePurchaseRecordDomain.confirmSuccess("PN-3");

        verify(packagePurchaseRecordRepository).confirm("PN-3");
    }

    @Test
    @DisplayName("确认未命中不抛错")
    void shouldTolerateConfirmMiss() {
        when(packagePurchaseRecordRepository.confirm("PN-4")).thenReturn(0);

        assertDoesNotThrow(() -> packagePurchaseRecordDomain.confirmSuccess("PN-4"));
    }

    @Test
    @DisplayName("关闭按购买单号置为已关闭")
    void shouldCloseByPurchaseNo() {
        packagePurchaseRecordDomain.close("PN-5");

        verify(packagePurchaseRecordRepository).close("PN-5");
    }

    @Test
    @DisplayName("已购次数委托仓储统计")
    void shouldDelegateCountPurchased() {
        when(packagePurchaseRecordRepository.countPurchased(1L, PurseEnum.User.SUPPLIER, List.of(100L)))
                .thenReturn(2L);

        assertEquals(2L, packagePurchaseRecordDomain.countPurchased(1L, PurseEnum.User.SUPPLIER, List.of(100L)));
    }

    @Test
    @DisplayName("分页查询委托仓储")
    void shouldDelegateQueryPage() {
        PackagePurchaseRecordQuery query = new PackagePurchaseRecordQuery();
        Page<PackagePurchaseRecordVO> page = new Page<>(1, 10);
        when(packagePurchaseRecordRepository.queryPage(query)).thenReturn(page);

        assertSame(page, packagePurchaseRecordDomain.queryPage(query));
    }
}
