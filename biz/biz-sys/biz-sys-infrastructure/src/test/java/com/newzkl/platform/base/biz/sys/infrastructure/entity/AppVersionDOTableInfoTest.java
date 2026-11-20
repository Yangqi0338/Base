package com.newzkl.platform.base.biz.sys.infrastructure.entity;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * app 版本 DO 装配测试
 *
 * <p>纯单测手工初始化 MP 的 TableInfo, 不连库; 校验 logo 字段自动映射为 logo 列,
 * AutoTable 启动时据此建列</p>
 *
 * @author KC
 */
@DisplayName("app 版本 DO 装配")
class AppVersionDOTableInfoTest {

    @Test
    @DisplayName("logo 字段映射为 logo 列")
    void initTableInfo_shouldResolveLogoColumn() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        // executor 为 @JsonSerializable JSON 列, 生产侧由 mpe 注入 JacksonTypeHandler, 单测显式注册
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);

        TableInfo tableInfo = assertDoesNotThrow(() -> TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(configuration, ""), AppVersionDO.class));

        TableFieldInfo logoField = tableInfo.getFieldList().stream()
                .filter(field -> "logo".equals(field.getColumn()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("logo 应映射到 logo 列"));

        assertEquals(String.class, logoField.getPropertyType());
    }
}
