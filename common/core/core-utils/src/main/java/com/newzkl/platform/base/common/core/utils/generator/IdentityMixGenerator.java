package com.newzkl.platform.base.common.core.utils.generator;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.StrJoiner;
import cn.hutool.core.util.*;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 身份混入编码生成器
 *
 * <p>格式: 4位混入码 + 日期 + 时间，去掉普通日期编码末尾的4位序列。
 * 混入码 = base36(murmur32(creatorId|clientCode|salt)) 取低 4 位,
 * 观感与随机尾巴无异, 不可肉眼反推身份; 全局唯一仍由时间戳 + 序列保证,
 * 混入码仅用于区分创建人 + 端, 撞码无害</p>
 *
 * <p>归属校验走 {@link #verify} 重算比对, 单向散列不可逆, 无需从码提取身份</p>
 *
 * @author KC
 */
@Slf4j
public class IdentityMixGenerator extends DateTimeGenerator {

    public List<String> fieldList = new ArrayList<>();
    private static final List<String> defaultFieldList = CollUtil.newArrayList("creatorId", "client");

    public IdentityMixGenerator() {
        super(true);
        this.fieldList.addAll(CollUtil.newArrayList(defaultFieldList));
    }

    /**
     * 创建固定前缀后带身份混入码的日期业务编码生成器
     *
     * @param fieldList 身份混入字段
     */
    public IdentityMixGenerator(String... fieldList) {
        super(true);
        if (ArrayUtil.isEmpty(fieldList)) {
            throw new PlatformException();
        }
        this.fieldList.addAll(CollUtil.newArrayList(fieldList));
    }

    /**
     * 混入码位数(base36)
     */
    public static final int MIX_LENGTH = 4;

    /**
     * 混入码取值空间: 36^4
     */
    private static final long MIX_SPACE = (long) Math.pow(36, MIX_LENGTH);

    private static String SALT = "newzkl";

    /**
     * 生成带身份混入码的编码
     *
     * @param entity
     */
    @Override
    public String nextUUID(Object... entity) {
        List<Object> objects = CollUtil.newArrayList(entity);
        Object length = objects.removeFirst();
        String dateCode = super.nextUUID(length);
        return mixCode(CollUtil.getFirst(objects), (Map<String, Object>) CollUtil.getLast(objects) , this.fieldList) + dateCode.substring(0, dateCode.length() - 4);
    }

    /**
     * 校验编码归属: 重算混入码与编码尾巴比对
     *
     * <p>旧码(无混入尾巴, 如 SS 前缀存量数据)不适用本校验, 调用方按前缀自行放行</p>
     *
     * @param code       完整业务编码(含业务前缀)
     * @param obj  对象
     * @return 尾巴与重算结果一致为 true
     */
    public boolean verify(String code, Object obj) {
        return StrUtil.isNotBlank(code)
                && code.contains(mixCode(obj, this.fieldList));
    }

    public static String mixCode(Object obj) {
        return mixCode(obj, IdentityMixGenerator.defaultFieldList);
    }

    public static String mixCode(List<Object> objList) {
        return mix(parseIdentity(objList));
    }

    public static String mixCode(Object obj, List<String> fieldList) {
        return mix(parseIdentity(obj, null, fieldList));
    }

    public static String mixCode(Object obj, Map<String, Object> extMap, List<String> fieldList) {
        List<String> codeLIst = parseIdentity(obj, extMap, fieldList);
        return mix(codeLIst);
    }

    private static String mix(List<String> mixCodeList) {
        String source = StrJoiner.of("|")
                .append(mixCodeList)
                .append(SALT)
                .toString();
        long hash = Integer.toUnsignedLong(HashUtil.murmur32(source.getBytes(StandardCharsets.UTF_8)));
        return StrUtil.padPre(Long.toString(hash % MIX_SPACE, 36), MIX_LENGTH, '0');
    }

    public static List<String> parseIdentity(Object obj) {
        return parseIdentity(obj, null, IdentityMixGenerator.defaultFieldList);
    }

    public static List<String> parseIdentity(Object obj, Map<String, Object> extMap, List<String> fieldList) {
        List<String> newFieldList = CollUtil.newArrayList(fieldList);

        List<Object> fieldValueList = new ArrayList<>();
        if (obj != null) {
            newFieldList.removeIf(field-> {
                Object fieldValue = ReflectUtil.getFieldValue(obj, field);
                if (fieldValue != null) {
                    fieldValueList.add(fieldValue);
                    return true;
                }
                return false;
            });

        }
        if (CollUtil.isNotEmpty(newFieldList) && MapUtil.isNotEmpty(extMap)) {
            newFieldList.forEach(field->
                    fieldValueList.add(extMap.getOrDefault(field, ""))
            );
        }
        List<String> mixCodeList = parseIdentity(fieldValueList);
        if (mixCodeList.size() < fieldList.size()) {
            log.warn("!!IdentityMixGenerator 参数缺失!!");
        }
        return mixCodeList;
    }

    public static List<String> parseIdentity(List<Object> mixCodeList) {
        return mixCodeList.stream().map(fieldValue-> {
            if (fieldValue instanceof IEnum<?> iEnum) {
                return iEnum.getCodeStr();
            }else {
                return StrUtil.toStringOrNull(fieldValue);
            }
        }).toList();
    }

}
