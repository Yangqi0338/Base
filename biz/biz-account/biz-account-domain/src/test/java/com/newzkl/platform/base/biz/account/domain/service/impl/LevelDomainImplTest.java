package com.newzkl.platform.base.biz.account.domain.service.impl;

import com.newzkl.platform.base.biz.account.domain.repository.LevelRepository;
import com.newzkl.platform.base.biz.account.model.assembler.LevelAssembler;
import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.req.LevelReq;
import com.newzkl.platform.base.biz.account.model.level.vo.LevelVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code LevelDomainImpl} 通用权益等级保存测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器, 不连数据库。覆盖多级别保存、重复级别拒绝、
 * 不同权益场景复用级别、修改不可变更组合
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("通用权益等级保存")
class LevelDomainImplTest {

    @Mock
    private LevelRepository levelRepository;

    @Mock
    private LevelAssembler levelAssembler;

    private LevelDomainImpl levelDomain;

    @BeforeEach
    void setUp() {
        levelDomain = new LevelDomainImpl(levelRepository, levelAssembler);
    }

    /**
     * 构造等级保存入参
     *
     * @param planType 权益场景
     * @param value    级别
     * @return 保存入参
     */
    private LevelReq req(PrivilegeEnum.PlanType planType, Integer value) {
        LevelReq req = new LevelReq();
        req.setType(AccountEnum.Client.SUPPLIER);
        req.setPlanType(planType);
        req.setValue(value);
        req.setName("等级" + value);
        req.setEnable(CommonEnum.YesOrNo.YES);
        req.setSort(value);
        return req;
    }

    /**
     * 构造已有等级
     *
     * @param planType 权益场景
     * @param value    级别
     * @return 等级视图
     */
    private LevelVO vo(PrivilegeEnum.PlanType planType, Integer value) {
        LevelVO vo = new LevelVO();
        vo.setId(1L);
        vo.setType(AccountEnum.Client.SUPPLIER);
        vo.setPlanType(planType);
        vo.setValue(value);
        return vo;
    }

    @Test
    @DisplayName("同一端同一场景可保存 1/2/3 级")
    void shouldSaveMultipleLevels() {
        when(levelRepository.list(any())).thenReturn(List.of());
        when(levelAssembler.req2VO(any(LevelReq.class))).thenAnswer(invocation -> {
            LevelReq req = invocation.getArgument(0);
            LevelVO vo = new LevelVO();
            vo.setType(req.getType());
            vo.setPlanType(req.getPlanType());
            vo.setValue(req.getValue());
            return vo;
        });
        when(levelRepository.save(any())).thenReturn(1L);

        for (int value = 1; value <= 3; value++) {
            levelDomain.save(req(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE, value));
        }

        ArgumentCaptor<LevelVO> captor = ArgumentCaptor.forClass(LevelVO.class);
        verify(levelRepository, times(3)).save(captor.capture());
        assertEquals(List.of(1, 2, 3), captor.getAllValues().stream().map(LevelVO::getValue).toList());
    }

    @Test
    @DisplayName("重复级别被业务错误拒绝")
    void shouldRejectDuplicateLevel() {
        when(levelRepository.list(any())).thenReturn(List.of(vo(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE, 2)));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> levelDomain.save(req(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE, 2)));

        assertEquals(BaseErrorCode.EXIST_DATA.getCode(), exception.getCode());
        verify(levelRepository, never()).save(any());
    }

    @Test
    @DisplayName("不同权益场景可复用相同级别")
    void shouldAllowSameLevelInDifferentPlanType() {
        when(levelRepository.list(any())).thenReturn(List.of());
        when(levelAssembler.req2VO(any(LevelReq.class))).thenReturn(new LevelVO());
        when(levelRepository.save(any())).thenReturn(1L);

        levelDomain.save(req(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE, 1));
        levelDomain.save(req(PrivilegeEnum.PlanType.VIP, 1));

        ArgumentCaptor<LevelQuery> captor = ArgumentCaptor.forClass(LevelQuery.class);
        verify(levelRepository, times(2)).list(captor.capture());
        assertEquals(List.of(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE, PrivilegeEnum.PlanType.VIP),
                captor.getAllValues().stream().map(LevelQuery::getPlanType).toList());
    }

    @Test
    @DisplayName("修改等级不可变更端/场景/级别组合")
    void shouldRejectChangingCombinationOnUpdate() {
        when(levelRepository.list(any()))
                .thenReturn(List.of(vo(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE, 1)));
        LevelReq req = req(PrivilegeEnum.PlanType.VIP, 1);
        req.setId(1L);

        BusinessException exception = assertThrows(BusinessException.class, () -> levelDomain.save(req));

        assertEquals(BaseErrorCode.PARAM.getCode(), exception.getCode());
        verify(levelRepository, never()).save(any());
    }

    @Test
    @DisplayName("修改等级只更新名称与权益")
    void shouldUpdateNameAndPermission() {
        when(levelRepository.list(any()))
                .thenReturn(List.of(vo(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE, 1)));
        when(levelAssembler.req2VO(any(LevelReq.class))).thenAnswer(invocation -> {
            LevelReq req = invocation.getArgument(0);
            LevelVO vo = new LevelVO();
            vo.setId(req.getId());
            vo.setType(req.getType());
            vo.setPlanType(req.getPlanType());
            vo.setValue(req.getValue());
            vo.setName(req.getName());
            return vo;
        });
        when(levelRepository.save(any())).thenReturn(1L);
        LevelReq req = req(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE, 1);
        req.setId(1L);
        req.setName("企业服务一级");

        levelDomain.save(req);

        ArgumentCaptor<LevelVO> captor = ArgumentCaptor.forClass(LevelVO.class);
        verify(levelRepository).save(captor.capture());
        assertEquals("企业服务一级", captor.getValue().getName());
        assertEquals(1, captor.getValue().getValue());
    }
}
