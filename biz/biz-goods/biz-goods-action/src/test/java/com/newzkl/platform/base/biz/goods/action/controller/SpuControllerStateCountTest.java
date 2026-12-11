package com.newzkl.platform.base.biz.goods.action.controller;

import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuService;
import com.newzkl.platform.base.biz.goods.application.service.SpuTagQueryService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuStateCountRes;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SPU 状态统计 HTTP 契约测试
 */
class SpuControllerStateCountTest {

    private final SpuDomain spuDomain = mock(SpuDomain.class);
    private SpuController controller;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        controller = new SpuController(spuDomain, mock(SpuService.class),
                mock(GoodsQueryService.class), mock(SpuTagQueryService.class));
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void returnsFiveStateCountsAndIgnoresLegacyQueryBody() throws Exception {
        when(spuDomain.spuStateCounts(7L)).thenReturn(stateCounts());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.SUPPLIER);
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            mvc.perform(post("/goods/spu/spuCount")
                            .contentType("application/json")
                            .content("{\"accountId\":999,\"state\":2,\"pageSize\":1,\"current\":3}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(5))
                    .andExpect(jsonPath("$.data[0].state").value(-1))
                    .andExpect(jsonPath("$.data[0].count").value(2))
                    .andExpect(jsonPath("$.data[1].count").value(0))
                    .andExpect(jsonPath("$.data[3].state").value(2))
                    .andExpect(jsonPath("$.data[3].count").value(3))
                    .andExpect(jsonPath("$.data[4].count").value(1))
                    .andExpect(jsonPath("$.data.records").doesNotExist())
                    .andExpect(jsonPath("$.data.current").doesNotExist());
        }
        verify(spuDomain).spuStateCounts(7L);
        verify(spuDomain, never()).querySpuPage(any());
    }

    @Test
    void nonSupplierIsRejectedWithoutQuerying() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.CHANNEL);

            assertThatThrownBy(this::invokeSpuCount)
                    .hasCauseInstanceOf(BusinessException.class)
                    .rootCause().hasMessage("无此服务");
        }
        verifyNoInteractions(spuDomain);
    }

    private Object invokeSpuCount() throws ReflectiveOperationException {
        Method method = Arrays.stream(SpuController.class.getMethods())
                .filter(item -> item.getName().equals("spuCount"))
                .findFirst().orElseThrow();
        if (method.getParameterCount() == 1) {
            return method.invoke(controller, new SpuQuery());
        }
        return method.invoke(controller);
    }

    private static List<SpuStateCountRes> stateCounts() {
        return List.of(count(SpuEnum.State.INIT, 2L), count(SpuEnum.State.STORE, 0L),
                count(SpuEnum.State.PLATFORM_DOWN, 0L), count(SpuEnum.State.SALE, 3L),
                count(SpuEnum.State.DOWN, 1L));
    }

    private static SpuStateCountRes count(SpuEnum.State state, Long count) {
        SpuStateCountRes result = new SpuStateCountRes();
        result.setState(state);
        result.setCount(count);
        return result;
    }
}
