package com.newzkl.platform.base.common.core.mybatis.support;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.SharedString;
import com.baomidou.mybatisplus.core.conditions.segments.MergeSegments;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;


@NoArgsConstructor
public class BaseLambdaUpdateWrapper<T> extends LambdaUpdateWrapper<T> {

    public BaseLambdaUpdateWrapper(Class<T> entityClass) {
        super(entityClass);
    }

    public BaseLambdaUpdateWrapper(T entity, Class<T> entityClass, AtomicInteger paramNameSeq, Map<String, Object> paramNameValuePairs, MergeSegments expression, SharedString lastSql, SharedString sqlComment, SharedString sqlFirst) {
        super(entity);
        setEntityClass(entityClass);
        this.paramNameSeq = paramNameSeq;
        this.paramNameValuePairs = paramNameValuePairs;
        this.expression = expression;
        this.lastSql = lastSql;
        this.sqlComment = sqlComment;
        this.sqlFirst = sqlFirst;
    }

    public <R> BaseLambdaUpdateWrapper<T> notEmptySet(SFunction<T, R> column, R value) {
        this.set(ObjectUtil.isNotEmpty(value), column, value);
        return this;
    }

    public <R> BaseLambdaUpdateWrapper<T> set(boolean condition, SFunction<T, R> column, R value) {
        super.set(condition, column, value);
        return this;
    }

    public <R> BaseLambdaUpdateWrapper<T> append(SFunction<T, R> column, R value) {
        return this.append(column, value,',');
    }

    /**
     * 在逗号拼接列尾部追加一个值（列空则直接赋值，NULL 安全）
     *
     * <p>IEnum 取 {@link IEnum#getCodeStr()} 与 {@code IEnumCommaListTypeHandler} 写入口径一致，
     * 保证追加后仍可按 code 反序列化；其它类型取 {@link String#valueOf(Object)}</p>
     *
     * @param column    逗号列表列
     * @param value     待追加值
     * @param separator 分隔符
     */
    public <R> BaseLambdaUpdateWrapper<T> append(SFunction<T, R> column, R value, Character separator) {
        if (ObjectUtil.isNotEmpty(value)) {
            String realColumn = columnToString(column);
            String appendValue = value instanceof IEnum<?> iEnum
                    ? iEnum.getCodeStr() : String.valueOf(value);
            appendValue = appendValue.replace("'", "''");
            this.setSql(String.format(
                    "%1$s = IF(%1$s IS NULL OR %1$s = '', '%3$s', CONCAT(%1$s, '%2$s', '%3$s'))",
                    realColumn, separator, appendValue));
        }
        return this;
    }

    public BaseLambdaUpdateWrapper<T> setDecrBy(SFunction<T, ?> column, Money money) {
        setDecrBy(money.greaterThanZero(), column, money.getCent());
        return this;
    }

    public BaseLambdaUpdateWrapper<T> setIncrBy(SFunction<T, ?> column, Money money) {
        setIncrBy(money.greaterThanZero(), column, money.getCent());
        return this;
    }

    public BaseLambdaUpdateWrapper<T> setDecrBy(SFunction<T, ?> column, Number num) {
        super.setDecrBy(CommonUtil.biggerThanZero(num), column, num);
        return this;
    }

    public BaseLambdaUpdateWrapper<T> setIncrBy(SFunction<T, ?> column, Number num) {
        super.setIncrBy(num != null, column, num);
        return this;
    }

    public BaseLambdaUpdateWrapper<T> setDecrBy(boolean condition, SFunction<T, ?> column, Money money) {
        setDecrBy(money.greaterThanZero(), column, money.getCent());
        return this;
    }

    public BaseLambdaUpdateWrapper<T> setIncrBy(boolean condition, SFunction<T, ?> column, Money money) {
        setIncrBy(money.greaterThanZero(), column, money.getCent());
        return this;
    }

    @Override
    public BaseLambdaUpdateWrapper<T> setDecrBy(boolean condition, SFunction<T, ?> column, Number val) {
        super.setDecrBy(condition, column, val);
        return this;
    }

    @Override
    public BaseLambdaUpdateWrapper<T> setIncrBy(boolean condition, SFunction<T, ?> column, Number val) {
        super.setIncrBy(condition, column, val);
        return this;
    }

    public BaseLambdaUpdateWrapper<T> setMinTime(SFunction<T, ?> column) {
        return setMinTime(column, LocalDateTime.now());
    }

    public BaseLambdaUpdateWrapper<T> setMinTime(SFunction<T, ?> column, LocalDateTime time) {
        if (time != null) {
            String realColumn = columnToString(column);
            this.setSql(StrUtil.indexedFormat("{0} = IFNULL(LEAST({0}, {1}), {1})", realColumn, DateUtil.formatLocalDateTime(time)));
        }
        return this;
    }

    public BaseLambdaUpdateWrapper<T> setIncrBy(boolean condition, SFunction<T, ?> column, SFunction<T, ?> otherColumn) {
        if (condition) {
            String realColumn = columnToString(column);
            String otherRealColumn = columnToString(otherColumn);
            this.setSql(String.format("%s = %s + %s", realColumn, realColumn, otherRealColumn));
        }
        return this;
    }

    public BaseLambdaUpdateWrapper<T> setIncrCount(SFunction<T, ?> column) {
        return setIncrBy(column, 1);
    }
}
