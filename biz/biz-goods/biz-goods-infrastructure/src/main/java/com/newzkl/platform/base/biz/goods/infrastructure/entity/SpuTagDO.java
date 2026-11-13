package com.newzkl.platform.base.biz.goods.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseCreatorDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.*;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import java.time.LocalDateTime;

/**
 * 商品当前标签
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "spu_tag", autoResultMap = true)
@TableIndexes(@TableIndex(name = "uk_spu_tag", fields = {"spuId", "tagCode"}, type = IndexTypeEnum.UNIQUE))
public class SpuTagDO extends BaseCreatorDO {
    /**
     * 平台原始商品主键
     */
    @ColumnNotNull
    private Long spuId;
    /**
     * 标签编码
     */
    @ColumnNotNull
    private SpuTagDefinition tagCode;
    /**
     * 生效时间
     */
    private LocalDateTime effectiveTime;
    /**
     * 失效时间
     */
    private LocalDateTime expireTime;
    /**
     * 最近判定时间
     */
    private LocalDateTime evaluatedTime;
}
