package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * @author muc_fang
 * @Description:
 * @date 2024/1/811:47
 */
@Data
public class SettlementConfigOutVO implements Serializable {
    private static final long serialVersionUID = -3404910633098886916L;

    /**
     * 供应商id
     */
    private Long id;

    /**
     * 配置
     */
    private SettlementConfigVO config;
}
