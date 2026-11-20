package com.newzkl.platform.base.biz.account.application.provider;

import com.newzkl.platform.base.biz.account.domain.service.LevelDomain;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelRpcVO;
import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.res.LevelRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 权益等级只读契约实现测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("权益等级只读契约")
class PrivilegeLevelFacadeProviderTest {

    @Mock
    private LevelDomain levelDomain;

    @InjectMocks
    private PrivilegeLevelFacadeProvider privilegeLevelFacadeProvider;

    @Test
    @DisplayName("按主键返回等级视图")
    void shouldGetLevelById() {
        when(levelDomain.list(any())).thenReturn(List.of(level()));
        PrivilegeLevelRpcQuery query = new PrivilegeLevelRpcQuery();
        query.setLevelId(1L);

        PrivilegeLevelRpcVO level = privilegeLevelFacadeProvider.getLevel(query);

        assertEquals(1L, level.getId());
        assertEquals(AccountEnum.Client.SUPPLIER, level.getClient());
        assertEquals(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE, level.getPlanType());
        assertEquals(1, level.getValue());
        assertEquals("企业服务一级", level.getName());
        assertEquals(CommonEnum.YesOrNo.YES, level.getEnable());
        ArgumentCaptor<LevelQuery> captor = ArgumentCaptor.forClass(LevelQuery.class);
        verify(levelDomain).list(captor.capture());
        assertEquals(1L, captor.getValue().getId());
    }

    @Test
    @DisplayName("等级不存在返回 null")
    void shouldReturnNullWhenLevelMissing() {
        when(levelDomain.list(any())).thenReturn(List.of());
        PrivilegeLevelRpcQuery query = new PrivilegeLevelRpcQuery();
        query.setLevelId(9L);

        assertNull(privilegeLevelFacadeProvider.getLevel(query));
    }

    @Test
    @DisplayName("按端与场景查询等级列表")
    void shouldListLevels() {
        when(levelDomain.list(any())).thenReturn(List.of(level()));
        PrivilegeLevelListRpcQuery query = new PrivilegeLevelListRpcQuery();
        query.setClient(AccountEnum.Client.SUPPLIER);
        query.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);

        List<PrivilegeLevelRpcVO> levels = privilegeLevelFacadeProvider.listLevels(query);

        assertEquals(1, levels.size());
        assertEquals(1L, levels.get(0).getId());
        ArgumentCaptor<LevelQuery> captor = ArgumentCaptor.forClass(LevelQuery.class);
        verify(levelDomain).list(captor.capture());
        assertEquals(AccountEnum.Client.SUPPLIER, captor.getValue().getType());
        assertEquals(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE, captor.getValue().getPlanType());
    }

    private LevelRes level() {
        LevelRes level = new LevelRes();
        level.setId(1L);
        level.setType(AccountEnum.Client.SUPPLIER);
        level.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
        level.setValue(1);
        level.setName("企业服务一级");
        level.setEnable(CommonEnum.YesOrNo.YES);
        return level;
    }
}
