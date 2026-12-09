package com.newzkl.platform.base.biz.supplier.model.req;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 供应商操作命令
 *
 * @author fang
 */
public class SupplierCmd {

    /**
     * 设置账期
     */
    @Data
    public static class PeriodSet {

        /**
         * 供应商账号 ID
         */
        @NotNull
        private Long id;

        /**
         * 账期配置
         */
        @NotNull
        private SettlementConfigVO periodSetConfig;
    }

    /**
     * 设置应付保证金
     */
    @Data
    public static class ShouldPromisePayAmountSet {

        /**
         * 供应商账号 ID
         */
        @NotNull
        private Long id;

        /**
         * 应付保证金金额
         */
        @NotNull
        private Money shouldPromisePayAmount;

        /**
         * 保证金缴纳配置
         */
        @NotNull
        private SupplierEnum.PromisePayConfig promisePayConfig;
    }

    /**
     * 追加经营行业
     */
    @Data
    public static class AddIndustry {

        /**
         * 供应商账号 ID
         */
        private Long accountId;

        /**
         * 行业 ID
         */
        @NotNull
        private List<Long> industryId;
    }
}
