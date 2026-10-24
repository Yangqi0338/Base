package com.newzkl.platform.base.biz.content.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.content.model.banner.enums.BannerBizType;
import com.newzkl.platform.base.biz.content.model.banner.enums.BannerJumpType;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

/**
 * 轮播图数据实体
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "banner_biz_type_enabled_sort", fields = {"bizType", "isEnabled", "sort", "delFlag"})
})
public class BannerDO extends BaseDO {

    /**
     * 业务类型
     */
    @ColumnNotNull(true)
    @ColumnType(value = MysqlTypeConstant.TINYINT)
    private BannerBizType bizType;

    /**
     * 轮播图地址
     */
    @ColumnNotNull(true)
    @ColumnType(length = 512)
    private String imageUrl;

    /**
     * 跳转类型
     */
    @ColumnNotNull(true)
    @ColumnType(value = MysqlTypeConstant.TINYINT)
    private BannerJumpType jumpType;

    /**
     * 跳转目标ID
     * @ext 现仅存讲师/课程主键, 由前端拼接详情接口
     */
    @ColumnNotNull(true)
    private Long jumpId;

    /**
     * 排序值
     * @ext 升序, 值越小越靠前
     */
    @ColumnNotNull(true)
    @ColumnDefault("0")
    private Integer sort;

    /**
     * 是否启用
     */
    @ColumnNotNull(true)
    @ColumnDefault("0")
    private CommonEnum.YesOrNo isEnabled;
}
