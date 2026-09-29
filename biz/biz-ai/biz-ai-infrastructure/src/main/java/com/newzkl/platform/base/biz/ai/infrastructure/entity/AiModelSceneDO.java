package com.newzkl.platform.base.biz.ai.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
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
 * AI 模型场景能力配置
 *
 * <p>一个模型按业务场景各存一条能力参数, 供平台配置与任务发起时按场景取用</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_model_scene")
@TableIndexes({
        @TableIndex(name = "model_scene", type = IndexTypeEnum.UNIQUE, fields = {"modelId", "sceneCode", "delFlag"}),
        @TableIndex(name = "model_enabled", fields = {"modelId", "enabled", "delFlag"})
})
public class AiModelSceneDO extends BaseDO {

    /**
     * 所属模型 ID
     */
    @ColumnNotNull(true)
    private Long modelId;

    /**
     * 场景编码
     * @ext 取 AiModelSceneCode 枚举名
     */
    @ColumnNotNull(true)
    @ColumnType(length = 32)
    private String sceneCode;

    /**
     * 场景名称
     */
    @ColumnNotNull(true)
    @ColumnType(length = 64)
    private String sceneName;

    /**
     * 是否启用
     * @ext 1 启用, 0 停用
     */
    @ColumnNotNull(true)
    @ColumnType(value = MysqlTypeConstant.TINYINT)
    private Integer enabled;

    /**
     * 输入图数量上限
     */
    private Integer inputImageCount;

    /**
     * 单张输入图大小上限
     * @ext 单位 MB
     */
    private Integer inputImageSizeMb;

    /**
     * 支持的输入图格式
     * @ext JSON 数组字符串
     */
    @ColumnType(value = MysqlTypeConstant.JSON)
    private String supportedFormats;

    /**
     * 商品描述字符数上限
     */
    private Integer descriptionLimit;

    /**
     * 支持的出图比例
     * @ext JSON 数组字符串
     */
    @ColumnType(value = MysqlTypeConstant.JSON)
    private String ratios;

    /**
     * 支持的出图分辨率
     * @ext JSON 数组字符串
     */
    @ColumnType(value = MysqlTypeConstant.JSON)
    private String resolutions;

    /**
     * 单次出图数量上限
     */
    private Integer outputCountLimit;

    /**
     * 最短时长
     * @ext 单位秒, 生视频场景使用
     */
    private Integer minDuration;

    /**
     * 最长时长
     * @ext 单位秒, 生视频场景使用
     */
    private Integer maxDuration;

    /**
     * 扩展配置
     * @ext JSON 对象字符串, 承载场景特有的补充参数
     */
    @ColumnType(value = MysqlTypeConstant.JSON)
    private String ext;
}