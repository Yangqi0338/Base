package com.newzkl.platform.base.biz.order.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.order.model.pallet.FreePostConditionVO;
import com.newzkl.platform.base.biz.order.model.pallet.RegionVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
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
public class FreightTemplateDO extends BaseDO {

    /**
     * 名称
     * @ext 查询
     */
    @Index
    private String name;
    /**
     * 是否包邮
     * @ext 0 不包邮，1 包邮
     */
    private Integer freePost;
    /**
     * 计价方式
     * @ext 1 按件数，2 按重量，3 按体积
     */
    private Integer pricingManner;
    /**
     * 是否指定条件包邮; 落库 0/1, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo isFreePostCondition;
    /**
     * 是否默认模板
     */
    private Integer isDefault;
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