package com.newzkl.platform.base.common.ddd.facade;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * CCI分销活动配置 VO
 *
 * <p>以 JSON 串存于字典 {@code DictEnum.Key.CCI_ACTIVITY_CONFIG} (字典码 1015),
 * 作为管理端新建分销活动时等级名称/奖项名称的默认值, 活动级可覆盖;
 * 同时承载 C 端提现入口/转赠入口与团队页展示开关。</p>
 *
 * <p>等级与代际固定五档: 代际 0 = 下单人 (自返奖励), 1 = 直接上级 (直推奖),
 * 2-4 = 间接上级 (团队奖), 与 {@code PurseEnum} 分佣入账口径一致。</p>
 *
 * @author noah
 */
@Data
public class CciActivityConfigVO implements Serializable {

    /**
     * 等级配置项列表
     *
     * @ext 固定 5 项 (generation 0-4), 顺序即页面展示顺序; 字典未配置时返回空列表由调用方兜底
     */
    private List<LevelItem> levels;

    /**
     * 提现设置 (C端对应账户是否展示提现入口)
     */
    private WithdrawSettings withdrawSettings;

    /**
     * 团队设置 (C端我的团队页是否展示对应团队)
     */
    private TeamSettings teamSettings;

    /**
     * 转赠设置 (C端对应账户是否展示转赠入口)
     */
    private TransferSettings transferSettings;

    /**
     * 月度分红比例 (百分数, 如 5.00 表示 5%)
     * @ext 活动账单月度分红结算参数: 预结算分红 = 项目月营收 × 比例, 实际结算分红 = 调整后项目月营收 × 比例; 字典未配置时调用方兜底 0
     */
    private BigDecimal monthlyDividendRatio;

    /**
     * 月度分红奖励名称 (C端展示月度分红时的奖励名, 如 生态共建回馈激励)
     * @ext 与 monthlyDividendRatio 同页配置; 字典未配置时调用方兜底空串
     */
    private String monthlyDividendRewardName;

    /**
     * 单个奖项等级项
     */
    @Data
    public static class LevelItem implements Serializable {

        /**
         * 代际 (0=下单人, 1=直接上级, 2-4=间接上级)
         */
        private Integer generation;

        /**
         * 等级名称 (如 报单者/一代/二代/三代/四代)
         */
        private String roleName;

        /**
         * 奖项名称 (如 自返奖励/直推奖/团队奖)
         */
        private String awardName;
    }

    /**
     * 提现设置项
     */
    @Data
    public static class WithdrawSettings implements Serializable {

        /**
         * 金豆 (余额) 账户是否展示提现入口
         */
        private Boolean balanceWithdraw;

        /**
         * CCI账户是否展示提现入口
         */
        private Boolean cciWithdraw;
    }

    /**
     * 团队设置项
     */
    @Data
    public static class TeamSettings implements Serializable {

        /**
         * 是否展示宣推 (直推) 团队
         */
        private Boolean showDirect;

        /**
         * 是否展示间推团队
         */
        private Boolean showIndirect;
    }

    /**
     * 转赠设置项
     */
    @Data
    public static class TransferSettings implements Serializable {

        /**
         * 金豆 (余额) 账户是否展示转赠入口
         */
        private Boolean balanceTransfer;

        /**
         * CCI账户是否展示转赠入口
         */
        private Boolean cciTransfer;
    }
}
