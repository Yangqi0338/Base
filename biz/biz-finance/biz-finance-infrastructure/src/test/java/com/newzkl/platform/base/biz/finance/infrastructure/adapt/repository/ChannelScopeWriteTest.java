package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.finance.infrastructure.dao.ConfigChannelDAO;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigChannelVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.auth.TenantChannelPolicy;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class ChannelScopeWriteTest {
    @Test
    void rejectsEveryCrossIdentityScopeBeforeWriting() {
        ConfigChannelDAO dao = mock(ConfigChannelDAO.class);
        var repository = new ConfigChannelRepositoryImpl(dao);
        ReflectionTestUtils.setField(repository, "tenantChannelPolicy", (TenantChannelPolicy) id -> id.equals(7L));
        for (var scope : ChannelEnum.PalletScope.values()) {
            var config = new ConfigChannelVO();
            config.setChannelId(scope.getCode() > 2 ? 8L : 7L);
            config.setPalletScope(scope);
            assertThrows(BusinessException.class, () -> repository.saveChannelConfig(config));
        }
        verifyNoInteractions(dao);
    }
}
