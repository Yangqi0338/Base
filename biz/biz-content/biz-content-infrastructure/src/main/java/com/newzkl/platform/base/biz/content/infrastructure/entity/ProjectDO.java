package com.newzkl.platform.base.biz.content.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.content.model.vo.ProjectExpandVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.mybatis.handler.CharSequenceCommaListTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.util.List;

/**
 * 项目数据对象
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class ProjectDO extends BaseDO {

    /**
     * 名称
     */
    private String name;

    /**
     * 简介
     *
     * @ext {@code desc} 为 SQL 保留字, 列名需反引号包裹。
     */
    @TableField("`desc`")
    private String desc;

    /**
     * 省编码
     */
    private Integer province;

    /**
     * 市编码
     */
    private Integer city;

    /**
     * 区编码
     */
    private Integer area;

    /**
     * 合作金额
     */
    private Money basicAmount;

    /**
     * 标签
     *
     * @ext 逗号分隔串
     */
    @TableField(typeHandler = CharSequenceCommaListTypeHandler.class)
    private List<String> flags;

    /**
     * 详情
     */
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String detail;

    /**
     * 项目扩展信息
     */
    @JsonSerializable
    private ProjectExpandVO expand;
}
