package com.newzkl.platform.base.biz.account.model.level.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 入会礼包升级条件值对象
 *
 * @author KC
 */
@Data
public class PackCondition implements Serializable {

    /**
     * 礼包价格
     */
    private Money amount;

    /**
     * 礼包商品 ID
     */
    private Long packGoodsId;

    /**
     * 礼包名称
     */
    private String packName;

    /**
     * 礼包图片
     */
    private String packImg;
}
