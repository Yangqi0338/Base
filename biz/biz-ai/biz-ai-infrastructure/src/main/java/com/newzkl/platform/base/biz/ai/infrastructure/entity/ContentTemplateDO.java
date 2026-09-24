package com.newzkl.platform.base.biz.ai.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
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
 * 通用内容模板数据实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("content_template")
@TableIndexes({
        @TableIndex(name = "code", type = IndexTypeEnum.UNIQUE, fields = {"templateCode"}),
        @TableIndex(name = "type_category_name", type = IndexTypeEnum.UNIQUE,
                fields = {"type", "category", "name", "delFlag"}),
        @TableIndex(name = "type_status_sort", fields = {"type", "status", "delFlag", "sort", "id"}),
        @TableIndex(name = "type_category_status", fields = {"type", "category", "status", "delFlag"})
})
public class ContentTemplateDO extends BaseDO {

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
     * 使用场景代码
     * @ext 一条模板对应一个场景，未指定时使用 GENERAL
     */
    @ColumnNotNull(true)
    @ColumnType(length = 64)
    private String category;

    /**
     * 运营展示名称
     */
    @ColumnNotNull(true)
    @ColumnType(length = 128)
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
    private Integer status;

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
