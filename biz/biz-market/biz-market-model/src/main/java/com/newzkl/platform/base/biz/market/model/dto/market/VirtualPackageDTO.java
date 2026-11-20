package com.newzkl.platform.base.biz.market.model.dto.market;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import lombok.Data;

import java.util.List;

/**
 * 通用套餐领域对象
 *
 * <p>虚拟商品的一种: 购买后转为席位 / 算力 / 上链次数额度, 不走 SPU 下单发货链路</p>
 */
@Data
public class VirtualPackageDTO extends BaseDTO {

    /**
     * 套餐编码
     */
    private String packageCode;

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
     * 套餐角标文案
     */
    private String badgeText;

    /**
     * 套餐描述
     */
    private String packageDescribe;

    /**
     * 基础额度
     */
    private Long baseQuota;

    /**
     * 赠送额度
     */
    private Long giftQuota;

    /**
     * 套餐现价 (元)
     */
    private Money packagePrice;

    /**
     * 划线原价 (元)
     */
    private Money originalPrice;

    /**
     * 划线原价描述
     */
    private String originalPriceDesc;

    /**
     * 权益说明
     */
    private List<String> benefitDescriptions;

    /**
     * 可售身份集合
     */
    private List<AccountEnum.Identity> saleScope;

    /**
     * 限购数量 (null 表示不限购)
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
     * 展示排序
     */
    private Integer sort;

    /**
     * 状态
     */
    private CommonEnum.YesOrNo state;
}
