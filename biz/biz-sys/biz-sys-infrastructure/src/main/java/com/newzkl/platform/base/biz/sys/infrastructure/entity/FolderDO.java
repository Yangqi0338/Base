package com.newzkl.platform.base.biz.sys.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.sys.FolderEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * 文件夹
 *
 * <p>按账号、业务类型隔离; 每账号每类型一个默认文件夹</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("folder")
@TableIndexes({
        @TableIndex(name = "account_type_sort", fields = {"accountId", "type", "delFlag", "sort"}),
        @TableIndex(name = "account_type_default", type = IndexTypeEnum.UNIQUE,
                fields = {"accountId", "type", "defaultKey", "delFlag"})
})
public class FolderDO extends BaseDO {

    /**
     * 账号 ID
     */
    @ColumnNotNull
    private Long accountId;

    /**
     * 文件夹业务类型
     */
    @ColumnNotNull
    private FolderEnum.Type type;

    /**
     * 文件夹名称
     */
    @ColumnNotNull
    @ColumnType(length = 32)
    private String name;

    /**
     * 图标地址
     */
    @ColumnType(length = 512)
    private String icon;

    /**
     * 条目数量
     */
    @ColumnNotNull
    @ColumnDefault("0")
    private Integer count;

    /**
     * 排序
     */
    @ColumnNotNull
    @ColumnDefault("0")
    private Integer sort;

    /**
     * 是否默认文件夹
     */
    @ColumnNotNull
    @ColumnDefault("0")
    private CommonEnum.YesOrNo isDefault;

    /**
     * 默认文件夹唯一键
     * @ext 默认文件夹为 1、其余为 NULL, 配合唯一索引保证每账号每类型只有一个默认文件夹
     */
    @ColumnType("tinyint GENERATED ALWAYS AS (IF(is_default = 1, 1, NULL)) STORED")
    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private Integer defaultKey;
}
