package com.newzkl.platform.base.biz.market.model.req.market;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 兑换码批次创建请求对象
 */
@Data
public class RedemptionCodeBatchCreateReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 活动名称
     */
    @NotBlank(message = "活动名称不能为空")
    @Size(max = 50, message = "活动名称长度不能超过50")
    private String activityName;

    /**
     * 活动简称
     */
    @Size(max = 20, message = "活动简称长度不能超过20")
    private String activityShortName;

    /**
     * 活动说明
     */
    @Size(max = 200, message = "活动说明长度不能超过200")
    private String activityDescription;

    /**
     * 关联词
     * @ext 仅用于内部记录与列表筛选, 如 客户A兑换码
     */
    @Size(max = 50, message = "关联词长度不能超过50")
    private String associationWord;

    /**
     * 关联类型
     */
    @NotNull(message = "关联类型不能为空")
    private RedemptionCodeEnum.RelationType relationType;

    /**
     * 关联ID
     * @ext 当前固定为服务套餐ID
     */
    @NotNull(message = "关联套餐不能为空")
    private Long relationId;

    /**
     * 适用对象集合
     */
    @NotEmpty(message = "适用对象不能为空")
    private List<AccountEnum.Identity> applicableIdentities;

    /**
     * 兑换开始时间
     */
    @NotNull(message = "兑换开始时间不能为空")
    private LocalDateTime startTime;

    /**
     * 兑换截止时间
     */
    @NotNull(message = "兑换截止时间不能为空")
    private LocalDateTime endTime;

    /**
     * 生成数量
     */
    @NotNull(message = "生成数量不能为空")
    @Min(value = 1, message = "生成数量必须大于0")
    private Integer quantity;

    /**
     * 单账号使用限制
     * @ext 为空表示不限制
     */
    @Min(value = 1, message = "单账号使用限制不能小于1")
    private Integer perAccountLimit;
}
