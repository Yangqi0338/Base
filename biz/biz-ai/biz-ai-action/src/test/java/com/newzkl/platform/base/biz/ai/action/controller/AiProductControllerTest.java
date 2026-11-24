package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.biz.ai.domain.product.AiProductDomain;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AiProductControllerTest {

    private final AiProductDomain aiProductDomain = mock(AiProductDomain.class);

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new AiProductController(aiProductDomain))
            .build();

    @Test
    void generateSellingPointsReturnsTags() throws Exception {
        when(aiProductDomain.generateSellingPoints(List.of("https://oss/a.jpg"), "纯棉短袖T恤"))
                .thenReturn(List.of("纯棉透气", "宽松百搭"));

        mockMvc.perform(post("/ai/product/selling-points")
                        .contentType("application/json")
                        .content("""
                                {"imageUrls":["https://oss/a.jpg"],"mainTitle":"纯棉短袖T恤"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sellingPoints[0]").value("纯棉透气"))
                .andExpect(jsonPath("$.data.sellingPoints[1]").value("宽松百搭"));
        verify(aiProductDomain).generateSellingPoints(List.of("https://oss/a.jpg"), "纯棉短袖T恤");
    }

    @Test
    void generateSellingPointsRejectsEmptyImages() throws Exception {
        mockMvc.perform(post("/ai/product/selling-points")
                        .contentType("application/json")
                        .content("""
                                {"imageUrls":[],"mainTitle":"纯棉短袖T恤"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void generateSellingPointsRejectsTooManyImages() throws Exception {
        String imageUrls = IntStream.rangeClosed(1, 10)
                .mapToObj(index -> "\"https://oss/" + index + ".jpg\"")
                .collect(Collectors.joining(","));

        mockMvc.perform(post("/ai/product/selling-points")
                        .contentType("application/json")
                        .content("{\"imageUrls\":[" + imageUrls + "],\"mainTitle\":\"纯棉短袖T恤\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void generateSellingPointsRejectsNonHttpImage() throws Exception {
        mockMvc.perform(post("/ai/product/selling-points")
                        .contentType("application/json")
                        .content("""
                                {"imageUrls":["ftp://oss/a.jpg"],"mainTitle":"纯棉短袖T恤"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void generateSellingPointsAcceptsMissingTitle() throws Exception {
        when(aiProductDomain.generateSellingPoints(List.of("https://oss/a.jpg"), null))
                .thenReturn(List.of("纯棉透气"));

        mockMvc.perform(post("/ai/product/selling-points")
                        .contentType("application/json")
                        .content("""
                                {"imageUrls":["https://oss/a.jpg"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sellingPoints[0]").value("纯棉透气"));
        verify(aiProductDomain).generateSellingPoints(List.of("https://oss/a.jpg"), null);
    }

    @Test
    void generateSellingPointsRejectsTooLongTitle() throws Exception {
        mockMvc.perform(post("/ai/product/selling-points")
                        .contentType("application/json")
                        .content("{\"imageUrls\":[\"https://oss/a.jpg\"],\"mainTitle\":\""
                                + "纯".repeat(201) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void generateTitlePassesSpuIdAndReturnsTitles() throws Exception {
        when(aiProductDomain.generateTitles(isNull(), eq(4234L),
                eq(List.of("https://oss/a.jpg")), eq("夏季清凉")))
                .thenReturn(List.of("标题一", "标题二", "标题三"));

        mockMvc.perform(post("/ai/product/title")
                        .contentType("application/json")
                        .content("""
                                {"imageUrls":["https://oss/a.jpg"],"prompt":"夏季清凉","spuId":4234}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.titles[0]").value("标题一"))
                .andExpect(jsonPath("$.data.titles[2]").value("标题三"));
        verify(aiProductDomain).generateTitles(isNull(), eq(4234L),
                eq(List.of("https://oss/a.jpg")), eq("夏季清凉"));
    }

    @Test
    void generateTitleWithoutSpuIdPassesNull() throws Exception {
        when(aiProductDomain.generateTitles(isNull(), isNull(),
                eq(List.of("https://oss/a.jpg")), isNull()))
                .thenReturn(List.of("标题一", "标题二", "标题三"));

        mockMvc.perform(post("/ai/product/title")
                        .contentType("application/json")
                        .content("""
                                {"imageUrls":["https://oss/a.jpg"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.titles[0]").value("标题一"));
        verify(aiProductDomain).generateTitles(isNull(), isNull(),
                eq(List.of("https://oss/a.jpg")), isNull());
    }
}
