package com.newzkl.platform.base.biz.market.model.dto.market;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 兑换码核销结果领域对象
 *
 * <p>领域层完成校验与券码状态流转, 应用层按 activate 标记调用权益激活</p>
 */
@Data
public class RedemptionCodeRedeemDTO {

    /**
     * 券码
     */
    private String code;

    /**
     * 批次ID
     */
    private Long batchId;

    /**
     * 套餐ID
     */
    private Long packageId;

    /**
     * 套餐名称
     */
    private String packageName;

    /**
     * 等级ID
     */
    private Long levelId;

    /**
     * 等级名称
     */
    private String levelName;

    /**
     * 使用账号ID
     * @ext 仅在需要激活权益时写入
     */
    private Long accountId;

    /**
     * 端
     * @ext 仅在需要激活权益时写入
     */
    private AccountEnum.Client client;

    /**
     * 本次套餐有效期小时数
     * @ext 仅在需要激活权益时写入
     */
    private Integer validityHours;

    /**
     * 是否需要激活权益
     * @ext 同账号重复提交已使用券码时为 false
     */
    private boolean activate;

    /**
     * 权益到期时间
     * @ext 由应用层调用权益激活后回填
     */
    private LocalDateTime entitlementEndTime;
}
