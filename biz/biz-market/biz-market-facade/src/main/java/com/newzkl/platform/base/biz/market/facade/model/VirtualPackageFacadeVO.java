package com.newzkl.platform.base.biz.market.facade.model;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 套餐购买快照
 *
 * <p>只承载购买校验与额度入账所需字段, 避免财务域依赖套餐配置模型</p>
 */
@Data
public class VirtualPackageFacadeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 套餐主键
     */
    private Long id;

    /**
     * 套餐名称
     */
    private String packageName;

    /**
     * 套餐类型
     */
    private PackageEnum.Type packageType;

    /**
     * 关联权益等级ID
     * @ext 仅服务套餐使用, 其余类型为空
     */
    private Long levelId;

    /**
     * 基础额度
     */
    private Long baseQuota;

    /**
     * 赠送额度
     */
    private Long giftQuota;

    /**
     * 套餐现价
     */
    private Money packagePrice;

    /**
     * 可售身份集合
     */
    private List<AccountEnum.Identity> saleScope;

    /**
     * 限购数量 (空表示不限购)
     */
    private Integer purchaseLimit;

    /**
     * 限购维度
     */
    private PackageEnum.LimitDimension limitDimension;

    /**
     * 基础额度有效期小时数 (null 表示永久有效)
     */
    private Integer baseValidityHours;

    /**
     * 赠送额度有效期小时数 (null 表示永久有效)
     */
    private Integer giftValidityHours;

    /**
     * 状态
     */
    private CommonEnum.YesOrNo state;
}
