package com.newzkl.platform.base.common.ddd.action.config.json;

import cn.hutool.core.util.ArrayUtil;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.util.NameTransformer;
import com.newzkl.platform.base.common.ddd.model.annotation.JsonClientFilter;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

/**
 * {@link JsonClientFilter} 字段写出器
 *
 * <p>名单命中 == value 时整个字段不写出(连字段名), 否则委托原写出器输出</p>
 * <p>client 每次序列化时经 {@link SecurityUtils#getClientOrNull()} 解析, 无身份上下文视为不在名单</p>
 * <p>可见时委托原写出器而非 super: 原写出器可能是 UnwrappingBeanPropertyWriter 等子类,
 * 拷贝构造会切片掉子类行为(平展), 委托可完整保留</p>
 *
 * @author KC
 */
public class JsonClientFilterPropertyWriter extends BeanPropertyWriter {

    /**
     * 原写出器, 可见时的实际输出方
     */
    private final BeanPropertyWriter delegate;

    /**
     * 过滤方向: true=黑名单隐藏名单内, false=白名单仅名单内可见
     */
    private final boolean hideWhenMatched;

    /**
     * 身份名单
     */
    private final AccountEnum.Client[] clients;

    /**
     * 包装原写出器
     *
     * @param base            原写出器
     * @param hideWhenMatched 过滤方向
     * @param clients         身份名单
     */
    public JsonClientFilterPropertyWriter(BeanPropertyWriter base, boolean hideWhenMatched,
                                          AccountEnum.Client[] clients) {
        super(base);
        this.delegate = base;
        this.hideWhenMatched = hideWhenMatched;
        this.clients = clients;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void serializeAsField(Object bean, JsonGenerator gen, SerializerProvider prov) throws Exception {
        if (hidden()) {
            return;
        }
        delegate.serializeAsField(bean, gen, prov);
    }

    /**
     * {@inheritDoc}
     *
     * <p>数组形态(Shape.ARRAY)按位输出, 隐藏时写 null 占位, 不能吞位否则后续元素整体左移</p>
     */
    @Override
    public void serializeAsElement(Object bean, JsonGenerator gen, SerializerProvider prov) throws Exception {
        if (hidden()) {
            gen.writeNull();
            return;
        }
        delegate.serializeAsElement(bean, gen, prov);
    }

    /**
     * {@inheritDoc}
     *
     * <p>派生副本(如 JsonTranslate 的 Desc 伴生字段)经原写出器 rename 保留子类行为, 再重新包装过滤语义,
     * 使组合注解与模块注册顺序无关</p>
     */
    @Override
    public BeanPropertyWriter rename(NameTransformer transformer) {
        BeanPropertyWriter renamed = delegate.rename(transformer);
        return renamed == delegate ? this : new JsonClientFilterPropertyWriter(renamed, hideWhenMatched, clients);
    }

    /**
     * {@inheritDoc}
     *
     * <p>序列化委托原写出器, 指派序列化器须同步到委托方(如 JsonTranslate 对 Desc 伴生字段的指派)</p>
     */
    @Override
    public void assignSerializer(JsonSerializer<Object> ser) {
        delegate.assignSerializer(ser);
        super.assignSerializer(ser);
    }

    /**
     * {@inheritDoc}
     *
     * <p>resolve 在包装之后指派 null 序列化器, 不转发则委托方吞掉可见的 null 字段</p>
     */
    @Override
    public void assignNullSerializer(JsonSerializer<Object> nullSer) {
        delegate.assignNullSerializer(nullSer);
        super.assignNullSerializer(nullSer);
    }

    /**
     * {@inheritDoc}
     *
     * <p>resolve 在包装之后设置非平凡基类型, 不转发则委托方动态解析丢内容类型/多态信息</p>
     */
    @Override
    public void setNonTrivialBaseType(JavaType subtype) {
        delegate.setNonTrivialBaseType(subtype);
        super.setNonTrivialBaseType(subtype);
    }

    /**
     * 当前请求下是否隐藏该字段
     *
     * @return true=隐藏
     */
    private boolean hidden() {
        AccountEnum.Client current = SecurityUtils.getClientOrNull();
        return ArrayUtil.contains(clients, current) == hideWhenMatched;
    }
}