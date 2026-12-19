package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 钱包科目全量账户汇总查询
 */
@Data
public class PurseAggregateRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 钱包科目
     */
    private PurseEnum.Type purseType;
}
