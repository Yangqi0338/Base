package com.newzkl.platform.base.biz.market.action.controller;

import com.newzkl.platform.base.biz.market.application.service.MarketChannelRelationService;
import com.newzkl.platform.base.biz.market.application.service.MarketSupplierRelationService;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MarketSupplierBindControllerTest {

    @Test
    void supplierBindEndpointIsAvailable() throws Exception {
        MarketController controller = new MarketController(mock(MarketDomain.class),
                mock(MarketChannelRelationService.class), mock(MarketSupplierRelationService.class));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();

        mvc.perform(post("/market/platformSupplierBindMarket")
                        .contentType("application/json")
                        .content("{\"marketId\":10,\"supplierId\":20}"))
                .andExpect(status().isOk());
    }

    @Test
    void supplierBindEndpointIsRestrictedToPlatformAdmin() {
        Method endpoint = Arrays.stream(MarketController.class.getMethods())
                .filter(method -> method.getName().equals("platformSupplierBindMarket"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("缺少市场供应商绑定入口"));

        RoleLimit roleLimit = endpoint.getAnnotation(RoleLimit.class);
        assertNotNull(roleLimit);
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.ADMIN}, roleLimit.client());
    }
}
