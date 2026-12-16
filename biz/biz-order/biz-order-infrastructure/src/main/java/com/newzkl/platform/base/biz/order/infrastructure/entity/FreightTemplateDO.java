package com.newzkl.platform.base.biz.order.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.ddd.model.vo.FreePostConditionVO;
import com.newzkl.platform.base.common.ddd.model.vo.RegionVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.order.ExpressEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 运费模板实体
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_platform_template", type = IndexTypeEnum.UNIQUE,
                fields = {"platformTemplateId", "delFlag"})
})
public class FreightTemplateDO extends BaseDO {

    /** P 侧模板来源 ID，本地自建模板为空。 */
    private Long platformTemplateId;
    /** 是否合并计费。 */
    private CommonEnum.YesOrNo isGroupCalculate;

    /**
     * 名称
     * @ext 查询
     */
    @Index
    private String name;
    /**
     * 是否包邮
     */
    private CommonEnum.YesOrNo freePost;
    /**
     * 计价方式
     * @ext 1 按件数，2 按重量，3 按体积
     */
    private ExpressEnum.PriceType pricingManner;
    /**
     * 是否指定条件包邮;
     */
    private CommonEnum.YesOrNo isFreePostCondition;
    /**
     * 是否默认模板
     */
    private CommonEnum.YesOrNo isDefault;
    /**
     * 包邮条件
     */
    @JsonSerializable
    private FreePostConditionVO freePostCondition;
    /**
     * 地区运费规则
     */
    @JsonSerializable
    private List<RegionVO> regionSpec;
    /**
     * 账号ID
     * @ext 查询
     */
    @Index
    private Long accountId;
}