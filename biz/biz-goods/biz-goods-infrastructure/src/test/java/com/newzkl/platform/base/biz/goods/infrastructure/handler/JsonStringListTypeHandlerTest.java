package com.newzkl.platform.base.biz.goods.infrastructure.handler;

import com.newzkl.platform.base.common.core.mybatis.handler.JsonStringListTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.junit.jupiter.api.Test;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.CallableStatement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * SPU 列表字段历史数据兼容与 JSON 存储回归
 *
 * @author KC
 */
class JsonStringListTypeHandlerTest {

    private final JsonStringListTypeHandler handler = new JsonStringListTypeHandler();

    @Test
    void readsLegacySingleUrlAndEmptyValues() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.getString("video")).thenReturn("https://cdn.example/old.mp4", "", null, "  ");

        assertEquals(List.of("https://cdn.example/old.mp4"), handler.getNullableResult(rs, "video"));
        assertEquals(List.of(), handler.getNullableResult(rs, "video"));
        assertEquals(List.of(), handler.getNullableResult(rs, "video"));
        assertEquals(List.of(), handler.getNullableResult(rs, "video"));
    }

    @Test
    void readsOrderedJsonArrayThroughAllJdbcAccessors() throws Exception {
        String json = "[\"https://cdn.example/one.mp4\",\"https://cdn.example/two.mp4\"]";
        List<String> expected = List.of("https://cdn.example/one.mp4", "https://cdn.example/two.mp4");
        ResultSet rs = mock(ResultSet.class);
        CallableStatement cs = mock(CallableStatement.class);
        when(rs.getString("video")).thenReturn(json);
        when(rs.getString(1)).thenReturn(json);
        when(cs.getString(1)).thenReturn(json);

        assertEquals(expected, handler.getNullableResult(rs, "video"));
        assertEquals(expected, handler.getNullableResult(rs, 1));
        assertEquals(expected, handler.getNullableResult(cs, 1));
    }

    @Test
    void writesOrderedJsonArray() throws Exception {
        PreparedStatement ps = mock(PreparedStatement.class);

        handler.setNonNullParameter(ps, 1,
                List.of("https://cdn.example/one.mp4", "https://cdn.example/two.mp4"), JdbcType.VARCHAR);

        verify(ps).setString(1, "[\"https://cdn.example/one.mp4\",\"https://cdn.example/two.mp4\"]");
    }

    @Test
    void writesNullOnEmptyList() throws Exception {
        PreparedStatement ps = mock(PreparedStatement.class);

        handler.setNonNullParameter(ps, 1, List.of(), JdbcType.VARCHAR);

        verify(ps).setString(1, (String) null);
    }
}
