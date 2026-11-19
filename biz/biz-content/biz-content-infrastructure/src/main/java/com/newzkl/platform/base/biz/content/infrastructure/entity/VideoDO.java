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
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.time.LocalDateTime;

/**
 * 视频数据实体
 *
 * @author KC
 */
@Data
@TableName(autoResultMap = true)
@TableIndexes(@TableIndex(name = "material_spu_state", fields = {"materialId", "spuId", "state"}))
public class VideoDO extends BaseDO {

    /**
     * 视频名称
     */
    private String name;

    /**
     * 素材描述快照
     */
    @ColumnType(length = 1000)
    private String description;

    /**
     * 渠道展示商品名快照
     */
    @ColumnType(length = 255)
    private String spuName;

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
     */
    private VideoEnum.Type type;

    /**
     * 素材ID
     */
    private Long materialId;

    /**
     * 供应商ID
     */
    private Long supplierId;

    /**
     * 平台商品ID
     */
    private Long spuId;

    /**
     * 视频关联状态
     */
    private VideoEnum.State state;

    /**
     * 门店商品记录ID
     */
    @Index
    private Long goodsId;
}
