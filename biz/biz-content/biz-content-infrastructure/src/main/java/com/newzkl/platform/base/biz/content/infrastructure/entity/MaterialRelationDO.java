package com.newzkl.platform.base.biz.content.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.content.model.material.MaterialRelationType;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

/**
 * 素材关联数据对象
 *
 * <p>统一承载「业务对象 ↔ 素材」的多对多关系: 商品短视频引用素材库主键,
 * 项目视频等外置素材业务保存地址快照</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("material_relation")
@TableIndexes({
        @TableIndex(name = "type_biz_id", fields = {"type", "bizId", "delFlag", "sort"}),
        @TableIndex(name = "type_material_id", fields = {"type", "materialId", "delFlag"}),
        @TableIndex(name = "type_biz_material", type = IndexTypeEnum.UNIQUE,
                fields = {"type", "bizId", "materialId", "delFlag"})
})
public class MaterialRelationDO extends BaseDO {

    /**
     * 素材主键
     * @ext 外置素材业务为空
     */
    private Long materialId;

    /**
     * 业务主键 (SPU 主键 / 项目主键)
     */
    @ColumnNotNull(true)
    private Long bizId;

    /**
     * 业务类型
     * @ext 1 商品短视频, 2 项目视频
     */
    @ColumnNotNull(true)
    @ColumnType(value = MysqlTypeConstant.TINYINT)
    private MaterialRelationType type;

    /**
     * 业务展示名
     * @ext 项目视频名称; 商品短视频可空, 回显取素材名
     */
    @ColumnType(length = 255)
    private String name;

    /**
     * 外部素材地址
     * @ext 项目视频等外置素材必填; 素材库短视频可空
     */
    @ColumnType(length = 512)
    private String url;

    /**
     * 顺序
     * @ext 从 0 开始, 同业务下升序
     */
    private Integer sort;

    /**
     * 业务扩展信息
     */
    @ColumnType(length = 1024)
    private String extra;
}
