package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.io.Serializable;

/**
 * 入会礼包商品信息 (对外出参)
 *
 * <p>facade 自带 model, 物理禁引 biz-user-model。字段对齐消费方 biz-account
 * {@code PackGoodsApi.findByQuery} 的 {@code PackGoodsInfo}, 供升级校验。</p>
 *
 * @author KC
 */
@Data
public class PackGoodsRpcRes extends BaseRes {

    /**
     * 礼包金额 (分)
     */
    private Money amount;

    /**
     * 礼包对应等级值
     */
    private Integer level;

    /**
     * 类型
     */
    private AccountEnum.Identity type;

    /**
     * 礼包名称
     */
    private String name;
}
