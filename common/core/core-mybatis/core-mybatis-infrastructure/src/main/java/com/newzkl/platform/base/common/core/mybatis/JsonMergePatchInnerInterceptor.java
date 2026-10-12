package com.newzkl.platform.base.common.core.mybatis;

import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.core.toolkit.PluginUtils;
import com.baomidou.mybatisplus.core.toolkit.ReflectionKit;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.expression.operators.relational.ExpressionList;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.update.Update;
import net.sf.jsqlparser.statement.update.UpdateSet;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

/**
 * 对 @JsonSerializable 字段的 UPDATE 赋值统一应用 MySQL JSON_MERGE_PATCH。
 *
 * <p>此拦截器仅重写 SQL 表达式, JDBC 参数及其 TypeHandler 保持不变。</p>
 */
public class JsonMergePatchInnerInterceptor implements InnerInterceptor {

    private final ConcurrentMap<Class<?>, Set<String>> jsonColumnsCache = new ConcurrentHashMap<>();

    @Override
    public void beforePrepare(StatementHandler statementHandler, Connection connection, Integer transactionTimeout) {
        // 只拦截 UPDATE；查询、插入、删除保持 MyBatis-Plus 原始行为。
        PluginUtils.MPStatementHandler mpStatementHandler = PluginUtils.mpStatementHandler(statementHandler);
        MappedStatement mappedStatement = mpStatementHandler.mappedStatement();
        if (mappedStatement.getSqlCommandType() != SqlCommandType.UPDATE) {
            return;
        }

        // updateById / update(entity, wrapper) 从参数拿实体；自定义 Mapper 方法再从泛型兜底。
        Class<?> entityType = resolveEntityType(mappedStatement, mpStatementHandler.mPBoundSql().parameterObject());
        if (entityType == null) {
            return;
        }

        // 逻辑删除虽由 MyBatis-Plus 生成 UPDATE，但没有实体参数；不应进入 JSON 合并改写。
        if (isLogicDelete(mappedStatement, entityType)) {
            return;
        }

        Set<String> jsonColumns = getJsonColumns(entityType);
        if (jsonColumns.isEmpty()) {
            return;
        }

        String sql = mpStatementHandler.mPBoundSql().sql();
        // 先做轻量命中检查，普通表更新无需进入 JSqlParser。
        if (jsonColumns.stream().noneMatch(column -> containsIdentifier(sql, column))) {
            return;
        }

        try {
            Statement statement = CCJSqlParserUtil.parse(sql);
            if (statement instanceof Update update && rewriteJsonAssignments(update, jsonColumns)) {
                mpStatementHandler.mPBoundSql().sql(update.toString());
            }
        } catch (JSQLParserException e) {
            throw new IllegalStateException("无法解析 JSON 字段更新 SQL: " + mappedStatement.getId(), e);
        }
    }

    private boolean isLogicDelete(MappedStatement mappedStatement, Class<?> entityType) {
        TableInfo tableInfo = TableInfoHelper.getTableInfo(entityType);
        if (tableInfo == null || !tableInfo.isWithLogicDelete()) {
            return false;
        }
        String statementId = mappedStatement.getId();
        return statementId.endsWith(".delete");
    }

    private Class<?> resolveEntityType(MappedStatement mappedStatement, Object parameterObject) {
        if (parameterObject instanceof Map<?, ?> parameterMap) {
            Object entity = parameterMap.get(Constants.ENTITY);
            if (entity != null) {
                return entity.getClass();
            }

            Object wrapper = parameterMap.get(Constants.WRAPPER);
            if (wrapper instanceof AbstractWrapper<?, ?, ?> abstractWrapper
                    && abstractWrapper.getEntityClass() != null) {
                return abstractWrapper.getEntityClass();
            }
        } else if (parameterObject != null && TableInfoHelper.getTableInfo(parameterObject.getClass()) != null) {
            return parameterObject.getClass();
        }

        String statementId = mappedStatement.getId();
        int methodSeparator = statementId.lastIndexOf('.');
        if (methodSeparator < 0) {
            return null;
        }

        String mapperName = statementId.substring(0, methodSeparator);
        try {
            Class<?> mapperType = Class.forName(mapperName, false,
                    Thread.currentThread().getContextClassLoader());
            if (!BaseMapper.class.isAssignableFrom(mapperType)) {
                return null;
            }
            Class<?> entityType = ReflectionKit.getSuperClassGenericType(mapperType, BaseMapper.class, 0);
            return entityType == Object.class ? null : entityType;
        } catch (ClassNotFoundException | RuntimeException ignored) {
            return null;
        }
    }

    private Set<String> getJsonColumns(Class<?> entityType) {
        TableInfo tableInfo = TableInfoHelper.getTableInfo(entityType);
        if (tableInfo == null) {
            return Set.of();
        }
        // TableInfo 已完成字段到列名映射，缓存结果避免每条 UPDATE 重复反射。
        return jsonColumnsCache.computeIfAbsent(entityType, ignored -> tableInfo.getFieldList().stream()
                .filter(fieldInfo -> fieldInfo.getField().isAnnotationPresent(JsonSerializable.class))
                .map(TableFieldInfo::getColumn)
                .map(JsonMergePatchInnerInterceptor::normalizeIdentifier)
                .collect(Collectors.toUnmodifiableSet()));
    }

    private boolean rewriteJsonAssignments(Update update, Set<String> jsonColumns) throws JSQLParserException {
        boolean changed = false;
        for (UpdateSet updateSet : update.getUpdateSets()) {
            if (updateSet.getValues() == null || updateSet.getColumns().size() != updateSet.getValues().size()) {
                continue;
            }

            // 保持原表达式顺序，故 JDBC 参数与 ParameterMapping 数量、顺序均不变。
            List<Expression> expressions = new ArrayList<>(updateSet.getValues());
            boolean updateSetChanged = false;
            for (int index = 0; index < updateSet.getColumns().size(); index++) {
                Column column = updateSet.getColumn(index);
                Expression expression = expressions.get(index);
                if (!jsonColumns.contains(normalizeIdentifier(column.getColumnName()))
                        || isMergePatch(expression)) {
                    continue;
                }

                // 对象补丁合并到旧值；NULL 旧值按空对象处理，数组/标量仍由 MySQL 整体替换。
                expressions.set(index, CCJSqlParserUtil.parseExpression(
                        "JSON_MERGE_PATCH(COALESCE(" + column + ", JSON_OBJECT()), CAST("
                                + expression + " AS JSON))"));
                updateSetChanged = true;
            }

            if (updateSetChanged) {
                updateSet.setValues(new ExpressionList<>(expressions));
                changed = true;
            }
        }
        return changed;
    }

    private boolean isMergePatch(Expression expression) {
        return expression instanceof Function function
                && "JSON_MERGE_PATCH".equalsIgnoreCase(function.getName());
    }

    private static String normalizeIdentifier(String identifier) {
        return identifier.replace("`", "").replace("\"", "").replace("[", "").replace("]", "")
                .toLowerCase(Locale.ROOT);
    }

    private static boolean containsIdentifier(String sql, String identifier) {
        String normalizedSql = normalizeIdentifier(sql);
        int start = 0;
        while ((start = normalizedSql.indexOf(identifier, start)) >= 0) {
            int end = start + identifier.length();
            boolean leftBoundary = start == 0 || !isIdentifierCharacter(normalizedSql.charAt(start - 1));
            boolean rightBoundary = end == normalizedSql.length() || !isIdentifierCharacter(normalizedSql.charAt(end));
            if (leftBoundary && rightBoundary) {
                return true;
            }
            start = end;
        }
        return false;
    }

    private static boolean isIdentifierCharacter(char character) {
        return Character.isLetterOrDigit(character) || character == '_';
    }
}
