package com.newzkl.platform.base.biz.goods.action.controller;

import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuService;
import com.newzkl.platform.base.biz.goods.application.service.SpuTagQueryService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.MaterialInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SPU 视频追加绑定 HTTP 契约测试
 */
class SpuControllerVideoBindTest {

    private final SpuDomain spuDomain = mock(SpuDomain.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        SpuController controller = new SpuController(spuDomain, mock(SpuService.class),
                mock(GoodsQueryService.class), mock(SpuTagQueryService.class));
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, "7");
    }

    @AfterEach
    void clearAccount() {
        SecurityContextHolder.remove();
    }

    @Test
    void bindsVideosUsingLoggedInAccount() throws Exception {
        mvc.perform(post("/goods/spu/video/bind")
                        .contentType("application/json")
                        .content("{\"spuId\":9,\"video\":[{\"id\":11},{\"id\":22,\"url\":\"https://cdn/v.mp4\"}]}"))
                .andExpect(status().isOk());

        ArgumentCaptor<List<MaterialInfo>> video = ArgumentCaptor.forClass(List.class);
        verify(spuDomain).appendSpuVideos(org.mockito.ArgumentMatchers.eq(7L),
                org.mockito.ArgumentMatchers.eq(9L), video.capture());
        assertThat(video.getValue()).extracting(MaterialInfo::getId).containsExactly(11L, 22L);
        assertThat(video.getValue().get(1).getUrl()).isEqualTo("https://cdn/v.mp4");
    }

    @Test
    void explicitEmptyVideoListIsAccepted() throws Exception {
        mvc.perform(post("/goods/spu/video/bind")
                        .contentType("application/json")
                        .content("{\"spuId\":9,\"video\":[]}"))
                .andExpect(status().isOk());

        verify(spuDomain).appendSpuVideos(7L, 9L, List.of());
    }

    @Test
    void missingOrNullRequiredStructuresAreRejected() throws Exception {
        List<String> invalidRequests = List.of(
                "{\"video\":[]}",
                "{\"spuId\":9}",
                "{\"spuId\":9,\"video\":null}",
                "{\"spuId\":9,\"video\":[null]}");
        for (String request : invalidRequests) {
            mvc.perform(post("/goods/spu/video/bind")
                            .contentType("application/json")
                            .content(request))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(spuDomain);
    }

    @Test
    void endpointIsRestrictedToSupplierAndUsesEditPermission() {
        Method endpoint = Arrays.stream(SpuController.class.getMethods())
                .filter(method -> method.getName().equals("videoBind"))
                .findFirst().orElseThrow(() -> new AssertionError("缺少 SPU 视频整组绑定入口"));
        RoleLimit roleLimit = endpoint.getAnnotation(RoleLimit.class);
        FuncPermission permission = endpoint.getAnnotation(FuncPermission.class);

        assertThat(roleLimit).isNotNull();
        assertThat(roleLimit.value()).containsExactly(AccountEnum.Identity.SUPPLIER);
        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("修改商品");
    }

    @Test
    void requestDoesNotExposeTrustedAccountField() throws Exception {
        Class<?> command = Class.forName(
                "com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuVideoBindCommand");

        assertThat(Arrays.stream(command.getDeclaredFields())
                .anyMatch(field -> field.getName().equals("accountId"))).isFalse();
    }
}
