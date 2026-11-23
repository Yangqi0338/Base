package com.newzkl.platform.base.biz.market.model.req.market;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 通用套餐修改请求对象
 *
 * <p>套餐编码不在入参内, 套餐类型随入参传入仅用于校验不可修改</p>
 */
@Data
public class VirtualPackageUpdateReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 套餐ID
     */
    @NotNull(message = "套餐ID不能为空")
    private Long id;

    /**
     * 套餐名称
     */
    @NotBlank(message = "套餐名称不能为空")
    @Size(max = 20, message = "套餐名称长度不能超过20")
    private String packageName;

    /**
     * 套餐类型
     */
    @NotNull(message = "套餐类型不能为空")
    private PackageEnum.Type packageType;

    /**
     * 关联权益等级ID
     * @ext 服务套餐不传时默认供应商企业服务一级, 其余类型为空
     */
    private Long levelId;

    /**
     * 套餐角标文案
     */
    @Size(max = 6, message = "套餐角标长度不能超过6")
    private String badgeText;

    /**
     * 套餐描述
     */
    private String packageDescribe;

    /**
     * 基础额度
     */
    @Min(value = 0, message = "基础额度不能小于0")
    private Long baseQuota;

    /**
     * 赠送额度
     */
    @Min(value = 0, message = "赠送额度不能小于0")
    private Long giftQuota;

    /**
     * 套餐现价 (元, 0 表示免费)
     */
    private Money packagePrice;

    /**
     * 划线原价 (元)
     */
    private Money originalPrice;

    /**
     * 划线原价描述
     */
    @Size(max = 20, message = "划线原价描述长度不能超过20")
    private String originalPriceDesc;

    /**
     * 权益说明
     */
    @Size(max = 10, message = "权益说明不能超过10条")
    private List<@Size(max = 50, message = "每条权益说明长度不能超过50") String> benefitDescriptions;

    /**
     * 可售身份集合
     */
    @NotEmpty(message = "可售身份不能为空")
    private List<AccountEnum.Identity> saleScope;

    /**
     * 限购数量: 同一账号累计购买套餐次数上限 (null 表示不限购)
     */
    @Min(value = 1, message = "限购数量不能小于1")
    private Integer purchaseLimit;

    /**
     * 限购维度, 配置限购数量时必填
     */
    private PackageEnum.LimitDimension limitDimension;

    /**
     * 基础额度有效期小时数 (null 表示永久有效)
     */
    @Min(value = 1, message = "基础额度有效期小时数不能小于1")
    private Integer baseValidityHours;

    /**
     * 赠送额度有效期小时数 (null 表示永久有效)
     */
    @Min(value = 1, message = "赠送额度有效期小时数不能小于1")
    private Integer giftValidityHours;

    /**
     * 展示排序
     */
    private Integer sort;
}
