package com.newzkl.platform.base.common.ddd.model;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import org.mapstruct.Named;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 基础转化实现
 *
 * @author kc
 */
@Component
public class BaseConvert {

    @Named("str2List")
    public List<String> str2List(String str) {
        return StrUtil.split(str, ",");
    }

    @Named("list2Str")
    public String list2Str(List<String> strList) {
        return CollUtil.join(strList, ",");
    }

    @Named("toJson")
    public String toJson(Object obj) {
        return JSONUtil.toJsonStr(obj);
    }

    @Named("getClass")
    public Class<?> getClass(Object obj) {
        if (obj == null) return null;
        return obj.getClass();
    }

    @Named("getClassName")
    public String getClassName(Object obj) {
        if (obj == null) return null;
        return obj.getClass().getCanonicalName();
    }

    /**
     * Map → JSON 字符串（用于领域模型的shipVO Map → DO的JSON字符串）
     */
    @Named("mapToJson")
    public String mapToJson(Map<String, Object> shipMap) {
        if (shipMap == null || shipMap.isEmpty()) {
            return "{}"; // 默认空JSON
        }
        return JSONUtil.toJsonStr(shipMap);
    }

    /**
     * JSON 字符串 → Map（用于DO的shipVO JSON → 领域模型的Map）
     */
    @Named("jsonToMap")
    public Map<String, Object> jsonToMap(String shipJson) {
        if (StringUtils.isEmpty(shipJson) || "{}".equals(shipJson)) {
            return new HashMap<>(); // 默认空Map
        }
        return JSONUtil.toBean(shipJson, Map.class);
    }

    /**
     * Integer code → IEnum 枚举实例
     *
     * <p>MapStruct {@code @Named} 方法: 源字段为 Integer code, 目标字段为 IEnum 枚举时引用。
     * 用法: {@code @Mapping(target="xxx", qualifiedByName="code2Enum")}</p>
     *
     * @param code  枚举 code (Integer)
     * @param clazz 目标枚举类 (必须实现 IEnum&lt;Integer&gt;)
     * @return 枚举实例, code 为 null 或无法识别时返回 null
     */
    @Named("code2Enum")
    public <E extends Enum<?> & com.newzkl.platform.base.common.core.model.enums.IEnum<Integer>> E code2Enum(Integer code, Class<E> clazz) {
        if (code == null) return null;
        for (E constant : clazz.getEnumConstants()) {
            if (code.equals(constant.getCode())) {
                return constant;
            }
        }
        return null;
    }

    /**
     * IEnum 枚举实例 → Integer code
     *
     * <p>MapStruct {@code @Named} 方法: 源字段为 IEnum 枚举, 目标字段为 Integer 时引用。
     * 用法: {@code @Mapping(target="xxx", qualifiedByName="enum2Code")}</p>
     *
     * @param enumVal 枚举实例
     * @return code, null 则返回 null
     */
    @Named("enum2Code")
    public Integer enum2Code(com.newzkl.platform.base.common.core.model.enums.IEnum<?> enumVal) {
        return enumVal == null ? null : (Integer) enumVal.getCode();
    }

}