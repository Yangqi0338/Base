package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;

/**
 * 蝉妈妈登录数据反序列化
 *
 * <p>兼容 data 为字符串或对象两种上游形态</p>
 *
 * @author KC
 */
public class ChanmamaLoginDataDeserializer extends JsonDeserializer<ChanmamaLoginDataDTO> {

    @Override
    public ChanmamaLoginDataDTO deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        JsonNode node = parser.getCodec().readTree(parser);
        ChanmamaLoginDataDTO data = new ChanmamaLoginDataDTO();
        if (node == null || node.isNull()) {
            return data;
        }
        if (node.isTextual()) {
            data.setToken(node.asText());
            return data;
        }
        data.setToken(text(node, "token"));
        data.setAccessToken(firstText(node, "access_token", "accessToken"));
        data.setAuthorization(text(node, "authorization"));
        return data;
    }

    /**
     * 读取文本字段
     *
     * @param node  数据节点
     * @param field 字段名
     * @return 文本值, 缺失返回 null
     */
    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    /**
     * 读取首个非空文本字段
     *
     * @param node   数据节点
     * @param fields 候选字段
     * @return 文本值, 全部缺失返回 null
     */
    private String firstText(JsonNode node, String... fields) {
        for (String field : fields) {
            String value = text(node, field);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
