package com.newzkl.platform.base.biz.goods.model.goods.req.virtual;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PackageEnum;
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
    @NotNull(message = "基础额度不能为空")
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
     * 额度单价 (元/单位)
     */
    private Money quotaUnitPrice;

    /**
     * 结算模式
     */
    @NotNull(message = "结算模式不能为空")
    private PackageEnum.SettlementMode settlementMode;

    /**
     * 可售身份集合
     */
    @NotEmpty(message = "可售身份不能为空")
    private List<AccountEnum.Identity> saleScope;

    /**
     * 限购数量 (null 表示不限购)
     */
    @Min(value = 1, message = "限购数量不能小于1")
    private Integer purchaseLimit;

    /**
     * 限购维度
     */
    private PackageEnum.LimitDimension limitDimension;

    /**
     * 有效期小时数 (null 表示永久有效)
     */
    @Min(value = 1, message = "有效期小时数不能小于1")
    private Integer validityHours;

    /**
     * 展示排序
     */
    private Integer sort;
}
