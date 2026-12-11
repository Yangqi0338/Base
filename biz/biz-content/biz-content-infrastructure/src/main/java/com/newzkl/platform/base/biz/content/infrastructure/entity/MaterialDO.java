package com.newzkl.platform.base.biz.content.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.time.LocalDateTime;

/**
 * 素材数据实体
 *
 * <p>供应商私有图片与视频仓库, 按账号隔离; 图片与视频统一以媒体类型区分</p>
 *
 * @author Reach
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("material")
@TableIndexes({
        @TableIndex(name = "material_no", type = IndexTypeEnum.UNIQUE, fields = {"materialNo"}),
        @TableIndex(name = "account_url", type = IndexTypeEnum.UNIQUE,
                fields = {"accountId", "bizTypeKey", "url", "delFlag"}),
        @TableIndex(name = "account_type_id", fields = {"accountId", "mediaType", "delFlag", "id"}),
        @TableIndex(name = "account_biz_id", fields = {"accountId", "bizType", "delFlag", "id"}),
        @TableIndex(name = "account_folder_id", fields = {"accountId", "folderId", "delFlag", "id"})
})
public class MaterialDO extends BaseDO {

    /**
     * 素材业务号
     */
    @ColumnNotNull
    @ColumnType(length = 64)
    @BusinessCode(BusinessType.Material)
    private String materialNo;

    /**
     * 账号 ID
     * @ext 素材隔离键, 一切读写条件都带此字段
     */
    @ColumnNotNull
    private Long accountId;

    /**
     * 媒体类型
     */
    @ColumnNotNull
    private MaterialEnum.MediaType mediaType;

    /**
     * 素材来源
     *
     * <p>区分素材进入素材库的业务入口</p>
     */
    @ColumnNotNull
    private MaterialEnum.Source source;

    /**
     * 素材业务类型
     *
     * <p>区分带业务素材与普通素材: 商品短视频/项目视频等; 普通素材为空。</p>
     */
    private MaterialEnum.BizType bizType;

    /**
     * 素材去重业务维度
     * @ext 普通素材的空业务类型归一为 0，避免唯一索引跳过 NULL
     */
    @ColumnType("tinyint GENERATED ALWAYS AS (IFNULL(biz_type, 0)) STORED")
    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private Integer bizTypeKey;

    /**
     * 素材展示名
     * @ext 同账号重名时后端自动追加后缀
     */
    @ColumnType(length = 255)
    private String name;

    /**
     * 素材描述
     */
    @ColumnType(length = 1000)
    private String description;

    /**
     * 审核状态
     */
    private AuditEnum.State auditState;

    /**
     * 审核完成时间
     */
    private LocalDateTime auditTime;

    /**
     * 最后拒绝原因
     */
    @ColumnType(length = 500)
    private String lastRefuseReason;

    /**
     * 素材地址
     * @ext 同账号同业务类型内唯一，跨业务允许复用媒体地址
     */
    @ColumnNotNull(true)
    @ColumnType(length = 512)
    private String url;

    /**
     * 文件格式
     */
    @ColumnType(length = 16)
    private String format;

    /**
     * 文件大小(字节)
     * @ext 以服务端回读结果为准
     */
    private Long sizeBytes;

    /**
     * 宽(像素)
     */
    private Integer width;

    /**
     * 高(像素)
     */
    private Integer height;

    /**
     * 视频时长(毫秒)
     * @ext 图片为空
     */
    private Integer durationMs;

    /**
     * 视频封面地址
     * @ext 图片为空
     */
    @ColumnType(length = 512)
    private String coverUrl;

    /**
     * 来源业务号
     * @ext AI 来源时存生成任务号, 本地上传为空
     */
    @ColumnType(length = 64)
    private String sourceBizNo;

    /**
     * 所属文件夹
     * @ext biz-sys 文件夹主键, 普通素材未选文件夹时落默认文件夹
     */
    private Long folderId;

    /**
     * 使用场景
     */
    private AiEnum.PromptCategory scene;
}
