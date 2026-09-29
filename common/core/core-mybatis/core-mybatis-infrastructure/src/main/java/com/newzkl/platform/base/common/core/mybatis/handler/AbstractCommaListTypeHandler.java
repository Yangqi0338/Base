package com.newzkl.platform.base.common.core.mybatis.handler;

import cn.hutool.core.util.StrUtil;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * List 基础类型字段 ↔ 逗号拼接字符串列 的抽象 TypeHandler
 *
 * <p>写: 元素 {@link #format} 后逗号拼接, 空 list 存 NULL;
 * 读: 逗号拆分去空白空段, 逐段 {@link #parse} 还原, 空列/空串得空 list</p>
 *
 * <p>用法: 字段级 {@code @TableField(typeHandler = XxxCommaListTypeHandler.class)},
 * DO 类头需 {@code @TableName(autoResultMap = true)}</p>
 *
 * @author KC
 */
public abstract class AbstractCommaListTypeHandler<T> extends BaseTypeHandler<List<T>> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, List<T> parameter, JdbcType jdbcType) throws SQLException {
        if (parameter == null || parameter.isEmpty()) {
            ps.setString(i, null);
            return;
        }
        ps.setString(i, String.join(",", parameter.stream().map(this::format).toList()));
    }

    @Override
    public List<T> getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return decode(rs.getString(columnName));
    }

    @Override
    public List<T> getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return decode(rs.getString(columnIndex));
    }

    @Override
    public List<T> getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return decode(cs.getString(columnIndex));
    }

    private List<T> decode(String column) {
        if (StrUtil.isBlank(column)) {
            return List.of();
        }
        return StrUtil.split(column, ',', true, true).stream().map(this::parse).filter(java.util.Objects::nonNull).toList();
    }

    /**
     * 单元素序列化为字符串段
     */
    protected String format(T element) {
        return String.valueOf(element);
    }

    /**
     * 字符串段还原为单元素
     */
    protected abstract T parse(String segment);
}
