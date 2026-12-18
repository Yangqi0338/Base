package com.newzkl.platform.base.common.ddd.utils;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;

import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * mybatis-plus自动填充字段值配置
 *
 * @author 孔祥基
 */

@Component
@Slf4j
public class AutoFillFieldValueConfig implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        fillExecutor(metaObject, true);
        Object creatorId = this.getFieldValByName("creatorId", metaObject);
        // 实体里主动指定了
        if (ObjectUtil.isEmpty(creatorId)) {
            this.setFieldValByName("creatorId", SecurityUtils.getAccountId(), metaObject);
        }
        Object createTime = this.getFieldValByName("createTime", metaObject);
        if (ObjectUtil.isEmpty(createTime)) {
            this.setFieldValByName("createTime", LocalDateTime.now(), metaObject);
        }
        Object delFlag = this.getFieldValByName("delFlag", metaObject);
        if (ObjectUtil.isEmpty(delFlag)) {
            this.setFieldValByName("delFlag", 0, metaObject);
        }
        fillBusinessCode(metaObject);
        updateFill(metaObject);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        fillExecutor(metaObject, false);
        // updateTime 是 BaseDO 顶层列(非 ExecutorDTO 字段), 直接填充 metaObject
        this.setFieldValByName("updateTime", LocalDateTime.now(), metaObject);
    }

    /**
     * 填充操作人信息
     *
     * <p>executor 为 null 时新建对象再填, 不能靠 instanceof 守卫(null 不匹配会整块跳过)</p>
     *
     * @param metaObject 元对象
     * @param insert     true 填创建人名称, false 填更新人
     */
    private void fillExecutor(MetaObject metaObject, boolean insert) {
        if (!metaObject.hasSetter("executor")) {
            return;
        }
        Object executorObj = this.getFieldValByName("executor", metaObject);
        ExecutorDTO executor = executorObj instanceof ExecutorDTO dto ? dto : new ExecutorDTO();
        if (insert) {
            executor.setCreatorName(SecurityUtils.getInfo().getNickname());
        } else {
            executor.setUpdater(SecurityUtils.getAccountId());
            executor.setUpdaterName(SecurityUtils.getInfo().getNickname());
        }
        this.setFieldValByName("executor", executor, metaObject);
    }

    /**
     * DO 类到 @BusinessCode 字段列表的缓存
     */
    private static final Map<Class<?>, List<Field>> CODE_FIELD_CACHE = new ConcurrentHashMap<>();

    /**
     * 填充标注 @BusinessCode 的空 String 字段
     *
     * <p>仅 insert 期触发,已有非空值则保留,兼容手动 set</p>
     *
     * @param metaObject 元对象
     */
    private void fillBusinessCode(MetaObject metaObject) {
        Object entity = metaObject.getOriginalObject();
        List<Field> fields = CODE_FIELD_CACHE.computeIfAbsent(entity.getClass(), this::resolveCodeFields);
        for (Field field : fields) {
            Object current = this.getFieldValByName(field.getName(), metaObject);
            if (ObjectUtil.isNotEmpty(current)) {
                continue;
            }
            BusinessCode anno = field.getAnnotation(BusinessCode.class);
            // 会员号与客户端无关，注册时可能尚无端标识。
            String code = anno.value() == BusinessType.MEMBER_NO
                    ? BusinessCodeUtil.generate(anno.value())
                    : BusinessCodeUtil.generateArgs(anno.value(), anno.length(), entity,
                            MapUtil.ofEntries(MapUtil.entry("client", SecurityUtils.getClientOrNull())));
            this.setFieldValByName(field.getName(), code, metaObject);
        }
    }

    /**
     * 解析类中标注 @BusinessCode 的 String 字段
     *
     * <p>向上遍历父类,只收 String 类型</p>
     *
     * @param clazz DO 类
     * @return 命中字段列表
     */
    private List<Field> resolveCodeFields(Class<?> clazz) {
        List<Field> result = new ArrayList<>();
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                if (field.isAnnotationPresent(BusinessCode.class) && field.getType() == String.class) {
                    result.add(field);
                }
            }
            current = current.getSuperclass();
        }
        return result;
    }
}
