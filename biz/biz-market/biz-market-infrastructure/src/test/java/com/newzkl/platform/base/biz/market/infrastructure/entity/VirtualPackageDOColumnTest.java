package com.newzkl.platform.base.biz.market.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.CharSequenceCommaListTypeHandler;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.autotable.annotation.OldColumnName;
import org.dromara.mpe.autofill.annotation.handler.CustomJacksonTypeHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 通用套餐表字段映射测试
 *
 * <p>赠送有效期沿用存量列, 权益说明按 JSON 存储, 单值有效期不再保留</p>
 */
@DisplayName("VirtualPackageDO 字段映射")
class VirtualPackageDOColumnTest {

    @Test
    @DisplayName("赠送有效期沿用 validity_hours 列")
    void shouldMapGiftValidityToLegacyColumn() throws NoSuchFieldException {
        Field field = VirtualPackageDO.class.getDeclaredField("giftValidityHours");
        OldColumnName annotation = field.getAnnotation(OldColumnName.class);
        assertNotNull(annotation, "giftValidityHours 缺少 @OldColumnName");
        assertEquals("validity_hours", annotation.value());
    }

    @Test
    @DisplayName("权益说明按逗号拼接存储")
    void shouldPersistBenefitDescriptionsAsCommaList() throws NoSuchFieldException {
        Field field = VirtualPackageDO.class.getDeclaredField("benefitDescriptions");
        TableField tableField = field.getAnnotation(TableField.class);
        assertNotNull(tableField, "benefitDescriptions 缺少 @TableField");
        assertEquals(CharSequenceCommaListTypeHandler.class, tableField.typeHandler());
    }

    @Test
    @DisplayName("单值有效期字段已移除")
    void shouldRemoveSingleValidityHours() {
        assertThrows(NoSuchFieldException.class,
                () -> VirtualPackageDO.class.getDeclaredField("validityHours"));
    }

    @Test
    @DisplayName("DO 装配可解析逗号列表与枚举列表列")
    void shouldResolveTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, CustomJacksonTypeHandler.class);

        assertDoesNotThrow(() -> TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(configuration, ""), VirtualPackageDO.class));
    }
}
