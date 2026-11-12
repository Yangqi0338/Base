package com.newzkl.platform.base.biz.goods.infrastructure.handler;

import com.alibaba.fastjson2.JSON;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * 商品视频列表持久化，兼容历史单 URL 和空字符串
 *
 * @author KC
 */
public class SpuVideoTypeHandler extends BaseTypeHandler<List<String>> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, List<String> parameter, JdbcType jdbcType)
            throws SQLException {
        ps.setString(i, JSON.toJSONString(parameter));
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

    /**
     * 将列表 JSON 或历史单路径转换为视频列表
     *
     * @param value 数据库原值
     * @return 视频路径列表
     */
    private List<String> parse(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        if (value.stripLeading().startsWith("[")) {
            return JSON.parseArray(value, String.class);
        }
        return List.of(value);
    }
}
