package com.newzkl.platform.base.common.core.mybatis.handler;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * {@code List<String>} ↔ TEXT 列 的 JSON 持久化处理器
 *
 * <p>写：序列化为 JSON 数组（如 {@code ["url1","url2"]}），空列表写 {@code null}。</p>
 * <p>读：列值以 {@code [} 开头时按 JSON 数组解析；否则视为单元素旧数据，整体作为一条记录返回，
 * 兼容历史单 URL / 单文本字段平滑迁移。空列、空串、空白串均返回空列表。</p>
 *
 * <p>用法：{@code @TableField(typeHandler = JsonStringListTypeHandler.class)}，
 * DO 类需 {@code @TableName(autoResultMap = true)}。</p>
 *
 * @author KC
 */
@Slf4j
public class JsonStringListTypeHandler extends BaseTypeHandler<List<String>> {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<String>> LIST_TYPE = new TypeReference<>() {};

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, List<String> parameter, JdbcType jdbcType)
            throws SQLException {
        if (parameter == null || parameter.isEmpty()) {
            ps.setString(i, null);
            return;
        }
        try {
            ps.setString(i, MAPPER.writeValueAsString(parameter));
        } catch (Exception e) {
            throw new SQLException("JsonStringListTypeHandler 序列化失败", e);
        }
    }

    @Override
    public List<String> getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return parse(rs.getString(columnName));
    }

    @Override
    public List<String> getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return parse(rs.getString(columnIndex));
    }

    @Override
    public List<String> getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return parse(cs.getString(columnIndex));
    }

    private List<String> parse(String value) {
        if (StrUtil.isBlank(value)) {
            return List.of();
        }
        if (value.stripLeading().startsWith("[")) {
            try {
                return MAPPER.readValue(value, LIST_TYPE);
            } catch (Exception e) {
                log.warn("JsonStringListTypeHandler JSON 解析失败，降级为单元素: value={}", value, e);
                return List.of(value);
            }
        }
        // 旧数据以逗号分隔存储，按逗号拆分兼容迁移
        return StrUtil.split(value, ',');
    }
}
