package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 蝉妈妈报文序列化规则回归
 *
 * @author KC
 */
class ChanmamaDtoSerializationTest {

    /**
     * 测试用 JSON 映射器
     */
    private final ObjectMapper objectMapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    @Test
    void deserializesSnakeCaseCalendarResponse() throws Exception {
        String json = "{\"errCode\":0,\"data\":[{\"day\":1765036800,\"end_day\":1765036800,"
                + "\"festival_type\":2,\"range_text\":\"\",\"show_surge_tag\":0,\"title\":\"大雪\"}]}";

        ChanmamaResponse<List<ChanmamaCalendarItemDTO>> response = objectMapper.readValue(json,
                new TypeReference<ChanmamaResponse<List<ChanmamaCalendarItemDTO>>>() {
                });

        assertThat(response.getErrCode()).isZero();
        assertThat(response.getData()).hasSize(1);
        assertThat(response.getData().get(0).getEndDay()).isEqualTo(1765036800L);
        assertThat(response.getData().get(0).getFestivalType()).isEqualTo(2);
        assertThat(response.getData().get(0).getShowSurgeTag()).isZero();
    }

    @Test
    void serializesDayQueryAsSnakeCase() throws Exception {
        ChanmamaDayQueryDTO query = new ChanmamaDayQueryDTO();
        query.setDay("2025-12-12");
        query.setTitle("双12");
        query.setFestivalType(3);

        String json = objectMapper.writeValueAsString(query);

        assertThat(json).contains("\"festival_type\":3");
        assertThat(json).doesNotContain("festivalType");
    }

    @Test
    void serializesCasAuthorizeCodeRequest() throws Exception {
        ChanmamaCasAuthorizeReqDTO request = new ChanmamaCasAuthorizeReqDTO();
        request.setAppId(10000L);
        request.setGrantType("code");
        request.setMobile("13800000000");
        request.setCode("123456");
        request.setDevice("PC");

        String json = objectMapper.writeValueAsString(request);

        assertThat(json).contains("\"appid\":10000");
        assertThat(json).contains("\"grant_type\":\"code\"");
        assertThat(json).contains("\"mobile\":\"13800000000\"");
        assertThat(json).contains("\"code\":\"123456\"");
        assertThat(json).contains("\"device\":\"PC\"");
    }

    @Test
    void serializesAccessTokenRequestWithMixedKeys() throws Exception {
        ChanmamaAccessTokenReqDTO request = new ChanmamaAccessTokenReqDTO();
        request.setFromPlatform("");
        request.setAppId(10000L);
        request.setTimeStamp(1765000000L);
        request.setToken("cas-token");
        request.setGrantType("cas");

        String json = objectMapper.writeValueAsString(request);

        assertThat(json).contains("\"from_platform\":\"\"");
        assertThat(json).contains("\"appId\":10000");
        assertThat(json).contains("\"timeStamp\":1765000000");
        assertThat(json).contains("\"token\":\"cas-token\"");
        assertThat(json).contains("\"grant_type\":\"cas\"");
    }

    @Test
    void deserializesCasAuthorizeToken() throws Exception {
        ChanmamaCasAuthorizeResponse response = objectMapper.readValue(
                "{\"code\":0,\"msg\":\"\",\"data\":{\"token\":\"cas-token\"}}",
                ChanmamaCasAuthorizeResponse.class);

        assertThat(response.getCode()).isZero();
        assertThat(response.getData().getToken()).isEqualTo("cas-token");
    }

    @Test
    void deserializesLoginDataFromTextOrObject() throws Exception {
        ChanmamaLoginResponse textResponse = objectMapper.readValue(
                "{\"errCode\":0,\"data\":\"jwt-token\"}", ChanmamaLoginResponse.class);
        ChanmamaLoginResponse objectResponse = objectMapper.readValue(
                "{\"errCode\":0,\"data\":{\"access_token\":\"jwt-access\"}}", ChanmamaLoginResponse.class);

        assertThat(textResponse.getData().getToken()).isEqualTo("jwt-token");
        assertThat(objectResponse.getData().getAccessToken()).isEqualTo("jwt-access");
    }
}
