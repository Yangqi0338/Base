package com.newzkl.platform.base.biz.ai.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

/**
 * 通用提示词模板数据实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_prompt_template")
@TableIndexes({
        @TableIndex(name = "code", type = IndexTypeEnum.UNIQUE, fields = {"templateCode"}),
        @TableIndex(name = "type_name", type = IndexTypeEnum.UNIQUE,
                fields = {"type", "name", "delFlag"}),
        @TableIndex(name = "type_status_sort", fields = {"type", "status", "delFlag", "sort", "id"}),
        @TableIndex(name = "type_status", fields = {"type", "status", "delFlag"})
})
public class PromptTemplateDO extends BaseDO {

    /**
     * 模板编码
     * @ext 创建后保持不变，用于稳定引用模板
     */
    @ColumnNotNull(true)
    @ColumnType(length = 64)
    private String templateCode;

    /**
     * 模板类型
     * @ext IMAGE_PROMPT 生图提示词，VIDEO_PROMPT 生视频提示词，COPYWRITING 文案
     */
    @ColumnNotNull(true)
    @ColumnType(length = 64)
    private String type;

    /**
     * 运营展示名称
     */
    @ColumnNotNull(true)
    @ColumnType(length = 15)
    private String name;

    /**
     * 模板正文
     */
    @ColumnNotNull(true)
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String content;

    /**
     * 启用状态
     * @ext 0 停用，1 启用
     */
    @ColumnNotNull(true)
    @ColumnDefault("0")
    @ColumnType(value = MysqlTypeConstant.TINYINT)
    private CommonEnum.YesOrNo status;

    /**
     * 排序值
     * @ext 值越小越靠前
     */
    @ColumnNotNull(true)
    @ColumnDefault("0")
    private Integer sort;

    /**
     * 类型差异化扩展配置
     */
    @ColumnType(value = MysqlTypeConstant.JSON)
    private String ext;

    /**
     * 运营备注
     */
    private String remark;

    /**
     * 编辑版本
     */
    @ColumnNotNull(true)
    @ColumnDefault("1")
    private Integer version;
}
