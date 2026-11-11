package com.newzkl.platform.base.common.ddd.action.config.json;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import com.newzkl.platform.base.common.ddd.model.annotation.JsonClientFilter;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link JsonClientFilter} 字段过滤修饰器
 *
 * <p>字段/getter 标 {@link JsonClientFilter} 时, 将写出器包装为 {@link JsonClientFilterPropertyWriter},
 * 注解取值在构建期读入, 是否输出在每次序列化时按当前请求 client 判定</p>
 * <p>不能在此直接移除写出器: changeProperties 每类只执行一次并被 Jackson 缓存, client 是请求级变量</p>
 *
 * @author KC
 */
public class JsonClientFilterSerializerModifier extends BeanSerializerModifier {

    /**
     * {@inheritDoc}
     */
    @Override
    public List<BeanPropertyWriter> changeProperties(SerializationConfig config,
                                                     BeanDescription beanDesc,
                                                     List<BeanPropertyWriter> beanProperties) {
        List<BeanPropertyWriter> result = new ArrayList<>(beanProperties.size());
        for (BeanPropertyWriter writer : beanProperties) {
            JsonClientFilter ann = writer.getAnnotation(JsonClientFilter.class);
            if (ann == null) {
                result.add(writer);
                continue;
            }
            result.add(new JsonClientFilterPropertyWriter(writer, ann.value(), ann.client()));
        }
        return result;
    }
}