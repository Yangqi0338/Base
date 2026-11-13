package com.newzkl.platform.base.biz.content.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import lombok.Data;
import org.dromara.autotable.annotation.ColumnComment;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.time.LocalDateTime;

/**
 * 视频数据实体
 *
 * @author KC
 */
@Data
@TableName(autoResultMap = true)
public class VideoDO extends BaseDO {

    /**
     * 视频名称
     */
    private String name;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 是否显示
     * @ext 0-不显示, 1-显示
     */
    private CommonEnum.YesOrNo isVisible;

    /**
     * 视频地址
     */
    private String videoUrl;

    /**
     * 视频封面地址
     */
    private String videoCoverUrl;

    /**
     * 发布人id
     */
    private Long issuerId;

    /**
     * 视频类型
     * @ext 0=普通视频, 1=商品视频
     */
    @ColumnType(value = MysqlTypeConstant.TINYINT)
    @ColumnComment("视频类型:0=普通视频,1=商品视频")
    private VideoEnum.Type type;

    /**
     * 素材ID
     * @ext 关联素材库
     */
    @ColumnComment("素材ID")
    private Long materialId;

    /**
     * 商品ID
     * @ext SPU主键，商品视频专用
     */
    @Index
    @ColumnComment("商品ID(SPU主键)")
    private Long goodsId;
}
