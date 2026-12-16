package com.newzkl.platform.base.biz.sys.action.controller;

import com.newzkl.platform.base.biz.sys.domain.service.DictDomain;
import com.newzkl.platform.base.biz.sys.domain.service.MemberNoConfigDomain;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfig;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 会员靓号配置接口与平台权限契约。 */
class MemberNoConfigControllerTest {
    @Test
    void shouldDelegateReadAndWrite() {
        MemberNoConfigDomain domain = mock(MemberNoConfigDomain.class);
        ConfigController controller = new ConfigController(mock(DictDomain.class), domain);
        MemberNoConfig config = new MemberNoConfig();
        when(domain.get()).thenReturn(config);

        assertSame(config, controller.memberNoConfigGet().getData());
        controller.memberNoConfigSet(config);
        verify(domain).save(config);
    }

    @Test
    void shouldUseAdminConfigRoutesAndPermissions() throws NoSuchMethodException {
        var type = ConfigController.class;
        var read = type.getMethod("memberNoConfigGet");
        var write = type.getMethod("memberNoConfigSet", MemberNoConfig.class);
        assertEquals("/admin/config", type.getAnnotation(RequestMapping.class).value()[0]);
        assertEquals("/memberNoConfigGet", read.getAnnotation(PostMapping.class).value()[0]);
        assertEquals("/memberNoConfigSet", write.getAnnotation(PostMapping.class).value()[0]);
        var parent = type.getAnnotation(FuncPermission.class);
        var permission = write.getAnnotation(FuncPermission.class);
        assertEquals("平台配置", parent.value());
        assertEquals("会员靓号配置修改", permission.value());
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.ADMIN}, parent.client());
        assertArrayEquals(parent.client(), permission.client());
    }
}
