package com.newzkl.platform.base.biz.ai.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * AI 提示词模板与使用场景关联
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_prompt_template_scene")
@TableIndexes({
        @TableIndex(name = "template_scene", type = IndexTypeEnum.UNIQUE,
                fields = {"templateId", "sceneCode", "delFlag"}),
        @TableIndex(name = "scene", fields = {"sceneCode", "delFlag"})
})
public class ContentTemplateSceneDO extends BaseDO {

    /**
     * 提示词模板主键
     */
    @ColumnNotNull(true)
    private Long templateId;

    /**
     * AI 使用场景编码
     */
    @ColumnNotNull(true)
    @ColumnType(length = 32)
    private String sceneCode;
}
