package com.newzkl.platform.base.common.core.mybatis.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;

import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;

/**
 * 基础数据库 逻辑删除 对象
 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class BaseCreatorDO extends BaseIdDO {

    /**
     * 创建人id
     */
    @TableField(fill = FieldFill.INSERT)
    protected Long creatorId;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    protected LocalDateTime createTime;

}
