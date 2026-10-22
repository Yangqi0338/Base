package com.newzkl.platform.base.biz.content.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.content.model.material.MaterialBizType;
import com.newzkl.platform.base.biz.content.model.material.MaterialMediaType;
import com.newzkl.platform.base.biz.content.model.material.MaterialSource;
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
 * 素材数据实体
 *
 * <p>供应商私有图片与视频仓库, 按账号隔离; 图片视频共用一张表, 以媒体类型区分</p>
 *
 * @author Reach
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("material")
@TableIndexes({
        @TableIndex(name = "material_no", type = IndexTypeEnum.UNIQUE, fields = {"materialNo"}),
        @TableIndex(name = "account_url", type = IndexTypeEnum.UNIQUE,
                fields = {"accountId", "url", "delFlag"}),
        @TableIndex(name = "account_type_id", fields = {"accountId", "mediaType", "delFlag", "id"}),
        @TableIndex(name = "account_biz_id", fields = {"accountId", "bizType", "delFlag", "id"})
})
public class MaterialDO extends BaseDO {

    /**
     * 素材业务号
     */
    @ColumnNotNull(true)
    @ColumnType(length = 64)
    private String materialNo;

    /**
     * 账号 ID
     * @ext 素材隔离键, 一切读写条件都带此字段
     */
    @ColumnNotNull(true)
    private Long accountId;

    /**
     * 媒体类型
     *
     * <p>图片/视频二分; 落库 TINYINT 码值由 {@link MaterialMediaType} 的 {@code @EnumValue} 映射, 列值不变</p>
     */
    @ColumnNotNull(true)
    @ColumnType(value = MysqlTypeConstant.TINYINT)
    private MaterialMediaType mediaType;

    /**
     * 素材来源
     *
     * <p>区分素材进入素材库的业务入口; 落库 TINYINT 码值由 {@link MaterialSource} 的 {@code @EnumValue} 映射, 列值不变</p>
     */
    @ColumnNotNull(true)
    @ColumnType(value = MysqlTypeConstant.TINYINT)
    private MaterialSource source;

    /**
     * 素材业务类型
     *
     * <p>区分带业务素材与普通素材: 商品短视频/项目视频等; 普通素材为空。</p>
     */
    @ColumnType(value = MysqlTypeConstant.TINYINT)
    private MaterialBizType bizType;

    /**
     * 素材展示名
     * @ext 同账号重名时后端自动追加后缀
     */
    @ColumnType(length = 255)
    private String name;

    /**
     * 素材地址
     * @ext 平台存储的公网地址, 与账号组成唯一索引防重复登记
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
}