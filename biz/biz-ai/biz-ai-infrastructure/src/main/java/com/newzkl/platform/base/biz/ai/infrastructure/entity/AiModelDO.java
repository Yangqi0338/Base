package com.newzkl.platform.base.biz.ai.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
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
 * AI 模型主数据
 *
 * <p>平台维护的模型清单, 记录模型标识与供应商通道代码; 场景能力参数见场景配置</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_model")
@TableIndexes({
        @TableIndex(name = "model_code", type = IndexTypeEnum.UNIQUE, fields = {"modelCode"}),
        @TableIndex(name = "type_status", fields = {"modelType", "status", "delFlag"})
})
public class AiModelDO extends BaseDO {

    /**
     * 模型编码
     * @ext 全平台唯一
     */
    @ColumnNotNull(true)
    @ColumnType(length = 64)
    private String modelCode;

    /**
     * 模型名称
     */
    @ColumnNotNull(true)
    @ColumnType(length = 128)
    private String modelName;

    /**
     * 供应商代码
     * @ext 模型归属的供应商通道标识
     */
    @ColumnNotNull(true)
    @ColumnType(length = 64)
    private String providerCode;

    /**
     * 模型能力类型
     * @ext 取 AiModelType 枚举名
     */
    @ColumnNotNull
    @ColumnType(length = 32)
    private AiEnum.ModelType modelType;

    /**
     * 模型运行状态
     * @ext 取 AiModelStatus 状态码
     */
    @ColumnNotNull(true)
    @ColumnType(value = MysqlTypeConstant.TINYINT)
    private AiEnum.ModelStatus status;

    /**
     * 模型图标
     */
    @ColumnType(length = 500)
    private String icon;
}