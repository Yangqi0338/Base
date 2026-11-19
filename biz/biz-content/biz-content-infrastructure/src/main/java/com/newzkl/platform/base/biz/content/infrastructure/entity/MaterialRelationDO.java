package com.newzkl.platform.base.biz.content.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.content.model.vo.MaterialRelationExpandVO;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
 * 素材关联数据对象
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "material_relation", autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "type_biz_id", fields = {"type", "bizId", "delFlag", "sort"}),
        @TableIndex(name = "type_material_id", fields = {"type", "materialId", "delFlag"}),
        @TableIndex(name = "type_biz_material", type = IndexTypeEnum.UNIQUE,
                fields = {"type", "bizId", "materialId", "delFlag"})
})
public class MaterialRelationDO extends BaseDO {

    /**
     * 素材主键
     */
    private Long materialId;

    /**
     * 业务主键 (SPU 主键 / 项目主键)
     */
    @ColumnNotNull
    private Long bizId;

    /**
     * 业务类型
     * @ext 1 商品短视频, 2 项目视频
     */
    @ColumnNotNull
    private MaterialEnum.BizType type;

    /**
     * 关联扩展信息
     */
    @JsonSerializable
    private MaterialRelationExpandVO expand;

    /**
     * 顺序
     * @ext 从 0 开始, 同业务下升序
     */
    private Integer sort;
}
