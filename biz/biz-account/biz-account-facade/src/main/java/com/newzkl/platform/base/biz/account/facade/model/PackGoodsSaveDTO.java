package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 入会礼包商品写入契约 (对外入参)
 *
 * <p>facade 自带 model, 物理禁引 biz-user-model。字段对齐消费方 biz-account
 * {@code PackGoodsApi.save} 的 {@code PackGoodsSaveReq}。</p>
 *
 * @author KC
 */
@Data
public class PackGoodsSaveDTO extends BaseDTO {

    /**
     * 类型
     */
    private AccountEnum.Identity type;

    /**
     * 礼包对应等级值
     */
    private Integer level;

    /**
     * 礼包图片
     */
    private String img;

    /**
     * 礼包金额
     */
    private Money amount;

    /**
     * 礼包名称
     */
    private String name;
}
