package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 平台裂变配置
 *
 * <p>以 JSON 串存于字典 {@code DictEnum.Key.FISSION_CONFIG} (字典码 1016),
 * 角色编码固定 0-6, 显示名称与开关由后台配置</p>
 *
 * @author noah
 */
@Data
public class FissionConfigVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 裂变角色列表
     * @ext 固定 7 项, 顺序即展示顺序
     */
    private List<RoleItem> roles;

    /**
     * 提现设置
     */
    private WithdrawSettings withdrawSettings;

    /**
     * 团队设置
     */
    private TeamSettings teamSettings;

    /**
     * 转赠设置
     */
    private TransferSettings transferSettings;

    /**
     * 账号名称
     */
    private AccountNames accountNames;

    /**
     * 构建默认配置
     *
     * @return 原型默认配置
     */
    public static FissionConfigVO defaultConfig() {
        FissionConfigVO config = new FissionConfigVO();
        List<RoleItem> roles = new ArrayList<>();
        for (FissionEnum.Role role : FissionEnum.Role.values()) {
            RoleItem item = new RoleItem();
            item.setRole(role.getCode());
            item.setDisplayName(role.getDefaultDisplayName());
            roles.add(item);
        }
        config.setRoles(roles);
        WithdrawSettings withdrawSettings = new WithdrawSettings();
        withdrawSettings.setBalanceWithdraw(Boolean.TRUE);
        withdrawSettings.setCciWithdraw(Boolean.FALSE);
        withdrawSettings.setCciCoinWithdraw(Boolean.FALSE);
        config.setWithdrawSettings(withdrawSettings);
        TeamSettings teamSettings = new TeamSettings();
        teamSettings.setShowDirect(Boolean.TRUE);
        teamSettings.setShowIndirect(Boolean.FALSE);
        config.setTeamSettings(teamSettings);
        TransferSettings transferSettings = new TransferSettings();
        transferSettings.setBalanceTransfer(Boolean.TRUE);
        transferSettings.setCciTransfer(Boolean.FALSE);
        config.setTransferSettings(transferSettings);
        AccountNames accountNames = new AccountNames();
        accountNames.setCommissionName("金豆");
        accountNames.setCciName("CCI");
        config.setAccountNames(accountNames);
        return config;
    }

    /**
     * 裂变角色项
     */
    @Data
    public static class RoleItem implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 角色编码
         * @ext 0=下单人, 1=直接上级, 2=间接上级, 3=三代, 4=四代, 5=店主, 6=店主的上级为店主
         */
        private Integer role;

        /**
         * 显示名称
         * @ext 允许为空, 不做长度校验
         */
        private String displayName;
    }

    /**
     * 提现设置
     */
    @Data
    public static class WithdrawSettings implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 金豆提现入口
         */
        private Boolean balanceWithdraw;

        /**
         * CCI提现入口
         */
        private Boolean cciWithdraw;

        /**
         * CCI币提现到金豆入口
         */
        private Boolean cciCoinWithdraw;
    }

    /**
     * 团队设置
     */
    @Data
    public static class TeamSettings implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 直推团队查看
         */
        private Boolean showDirect;

        /**
         * 间推团队查看
         */
        private Boolean showIndirect;
    }

    /**
     * 转赠设置
     */
    @Data
    public static class TransferSettings implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 金豆转赠入口
         */
        private Boolean balanceTransfer;

        /**
         * CCI转赠入口
         */
        private Boolean cciTransfer;
    }

    /**
     * 账号名称
     */
    @Data
    public static class AccountNames implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 佣金账号显示名
         * @ext 允许为空, 不做长度校验
         */
        private String commissionName;

        /**
         * CCI账号显示名
         * @ext 允许为空, 不做长度校验
         */
        private String cciName;
    }
}
