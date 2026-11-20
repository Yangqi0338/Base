package com.newzkl.platform.base.biz.account.action.controller;

import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.req.LevelReq;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 权益等级接口契约测试
 *
 * <p>断言对外路径、请求方式与平台管理员限制
 *
 * @author KC
 */
@DisplayName("权益等级接口契约")
class LevelControllerContractTest {

    @Test
    @DisplayName("暴露 /account/privilegeLevel/save 与 /list")
    void shouldExposePrivilegeLevelPaths() throws NoSuchMethodException {
        RequestMapping mapping = LevelController.class.getAnnotation(RequestMapping.class);
        assertNotNull(mapping);
        assertArrayEquals(new String[]{"/account/privilegeLevel"}, mapping.value());

        Method save = LevelController.class.getMethod("save", LevelReq.class);
        assertArrayEquals(new String[]{"/save"}, save.getAnnotation(PostMapping.class).value());

        Method list = LevelController.class.getMethod("list", LevelQuery.class);
        assertArrayEquals(new String[]{"/list"}, list.getAnnotation(PostMapping.class).value());
    }

    @Test
    @DisplayName("仅平台管理员可访问")
    void shouldLimitToPlatformAdmin() {
        RoleLimit limit = LevelController.class.getAnnotation(RoleLimit.class);
        assertNotNull(limit, "LevelController 必须声明 @RoleLimit");
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.ADMIN}, limit.client());
    }
}
