package com.newzkl.platform.base.biz.content.action.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.req.MaterialEditReq;
import com.newzkl.platform.base.biz.content.model.req.MaterialNoReq;
import com.newzkl.platform.base.biz.content.model.res.MaterialRes;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 素材详情编辑入口契约回归
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
class MaterialControllerEditTest {

    /**
     * 素材用例
     */
    @Mock
    private MaterialDomain service;

    /**
     * 素材入口
     */
    @InjectMocks
    private MaterialController controller;

    @AfterEach
    void clearAccount() {
        SecurityContextHolder.remove();
    }

    @Test
    void unauthenticatedDetailAndEditCannotReachService() {
        SecurityContextHolder.remove();
        assertThatThrownBy(() -> controller.detail(new MaterialNoReq("M1")))
                .isInstanceOf(BusinessException.class).hasMessage("请先登录");
        assertThatThrownBy(() -> controller.edit(new MaterialEditReq()))
                .isInstanceOf(BusinessException.class).hasMessage("请先登录");
        verifyNoInteractions(service);
    }

    @Test
    void detailUsesLoggedInAccount() {
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, "7");
        MaterialRes res = new MaterialRes();
        res.setMaterialNo("M1");
        when(service.detail(any(MaterialQuery.class))).thenReturn(res);

        assertThat(controller.detail(new MaterialNoReq("M1")).getData()).isSameAs(res);
        ArgumentCaptor<MaterialQuery> query = ArgumentCaptor.forClass(MaterialQuery.class);
        verify(service).detail(query.capture());
        assertThat(query.getValue().getAccountId()).isEqualTo(7L);
        assertThat(query.getValue().getMaterialNo()).isEqualTo("M1");
    }

    @Test
    void editUsesLoggedInAccountAndReturnsSuccess() {
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, "7");
        MaterialEditReq req = new MaterialEditReq();
        req.setMaterialNo("M1");
        req.setUrl("https://cdn/video.mp4");

        assertThat(controller.edit(req).getData()).isTrue();
        verify(service).edit(7L, req);
    }

    @Test
    void inheritedUrlAndMaterialNoAreBothRequired() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            MaterialEditReq req = new MaterialEditReq();
            assertThat(factory.getValidator().validate(req))
                    .extracting(violation -> violation.getPropertyPath().toString())
                    .containsExactlyInAnyOrder("url", "materialNo");
            req.setMaterialNo("M1");
            req.setUrl("https://cdn/video.mp4");
            assertThat(factory.getValidator().validate(req)).isEmpty();
        }
    }

    @Test
    void editRequestFieldsAreFlatAndDoNotExposeOwnership() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        MaterialEditReq req = mapper.readValue(
                "{\"materialNo\":\"M1\",\"url\":\"video.mp4\",\"coverUrl\":\"\",\"durationMs\":1000}",
                MaterialEditReq.class);
        JsonNode json = mapper.valueToTree(req);

        assertThat(req.getMaterialNo()).isEqualTo("M1");
        assertThat(req.getDurationMs()).isEqualTo(1000);
        assertThat(json.get("url").asText()).isEqualTo("video.mp4");
        assertThat(json.get("coverUrl").asText()).isEmpty();
        assertThat(json.has("accountId")).isFalse();
        assertThat(json.has("source")).isFalse();
        assertThat(json.has("mediaType")).isFalse();
    }
}
