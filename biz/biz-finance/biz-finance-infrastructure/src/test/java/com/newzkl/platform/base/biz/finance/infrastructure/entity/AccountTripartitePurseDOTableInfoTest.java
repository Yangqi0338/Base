package com.newzkl.platform.base.biz.finance.infrastructure.entity;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.biz.finance.model.purse.vo.ThirdPartyPurseExt;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.mpe.autofill.annotation.handler.CustomJacksonTypeHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 三方账户 DO 装配测试
 *
 * <p>纯单测手工初始化 MP 的 TableInfo, 不连库。裸 {@code initTableInfo} 会做 ResultMapping
 * 校验: 对象 JSON 列解析不出 typehandler 时当场抛 {@code No typehandler found for property ...},
 * 而不是像库里那样静默降级成 toString, 故可作为 {@code purse_ext} 影像列的回归哨。</p>
 */
@DisplayName("三方账户 DO 装配")
class AccountTripartitePurseDOTableInfoTest {

    @Test
    @DisplayName("purse_ext 影像列映射成立, 与 commit_info 报文列并存")
    void initTableInfo_shouldResolveJsonColumns() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ThirdPartyPurseExt.class, CustomJacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, CustomJacksonTypeHandler.class);

        TableInfo tableInfo = assertDoesNotThrow(() -> TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(configuration, ""), AccountTripartitePurseDO.class));

        TableFieldInfo purseExtField = tableInfo.getFieldList().stream()
                .filter(field -> "purse_ext".equals(field.getColumn()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("purseExt 应映射到 purse_ext 列"));

        assertEquals(ThirdPartyPurseExt.class, purseExtField.getPropertyType());
    }
}

