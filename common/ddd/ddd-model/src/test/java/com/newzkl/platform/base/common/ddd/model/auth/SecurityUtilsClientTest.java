package com.newzkl.platform.base.common.ddd.model.auth;

import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * SecurityUtils 客户端解析测试
 *
 * <p>锁住 getClient 委托 getClientOrNull 后的分支等价: 请求头优先、clientList 回落、facade 回 null、
 * 无身份时严格版抛 NO_CLIENT 而宽松版回 null</p>
 *
 * @author KC
 */
class SecurityUtilsClientTest {

    /**
     * 每例后清除线程身份上下文
     */
    @AfterEach
    void tearDown() {
        SecurityContextHolder.remove();
    }

    @Test
    @DisplayName("请求头 client 优先于 token clientList")
    void headerClientWins() {
        SecurityContextHolder.set(TokenConstants.REQUEST_CLIENT, "channel");
        SecurityContextHolder.set(TokenConstants.DETAILS_CLIENT, "admin");
        assertEquals(AccountEnum.Client.CHANNEL, SecurityUtils.getClient());
        assertEquals(AccountEnum.Client.CHANNEL, SecurityUtils.getClientOrNull());
    }

    @Test
    @DisplayName("无请求头时回落 clientList 首值")
    void clientListFirstValueFallback() {
        SecurityContextHolder.set(TokenConstants.DETAILS_CLIENT, "channel,admin");
        assertEquals(AccountEnum.Client.CHANNEL, SecurityUtils.getClient());
        assertEquals(AccountEnum.Client.CHANNEL, SecurityUtils.getClientOrNull());
    }

    @Test
    @DisplayName("未知请求头编码回落 clientList")
    void unknownHeaderCodeFallsBack() {
        SecurityContextHolder.set(TokenConstants.REQUEST_CLIENT, "wechat");
        SecurityContextHolder.set(TokenConstants.DETAILS_CLIENT, "admin");
        assertEquals(AccountEnum.Client.ADMIN, SecurityUtils.getClient());
    }

    @Test
    @DisplayName("facade 上下文无 client: getClient 回 null 不抛错")
    void facadeWithoutClientReturnsNull() {
        SecurityContextHolder.set(TokenConstants.FACADE, Boolean.TRUE);
        assertNull(SecurityUtils.getClient());
        assertNull(SecurityUtils.getClientOrNull());
    }

    @Test
    @DisplayName("无身份上下文: getClientOrNull 回 null, getClient 抛 NO_CLIENT")
    void noContextThrowsOnlyForStrictGetter() {
        assertNull(SecurityUtils.getClientOrNull());
        BusinessException ex = assertThrows(BusinessException.class, SecurityUtils::getClient);
        assertEquals(AccountErrorCode.NO_CLIENT.getCode(), ex.getCode());
    }
}