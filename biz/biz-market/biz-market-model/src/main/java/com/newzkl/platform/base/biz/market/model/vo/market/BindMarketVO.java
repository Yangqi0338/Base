package com.newzkl.platform.base.biz.market.model.vo.market;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 绑定市场VO对象
 *
 * @author niu
 * @description: 绑定市场VO对象
 * @date
 */
@Data
public class BindMarketVO {

    /** 主键ID */
    private Long id;

    /**
     * 市场id
     */
    private Long marketId;

    /**
     * 市场名称
     */
    private String marketName;

    /**
     * 市场简介
     */
    private String marketDesc;

    /**
     * 市场logo
     */
    private String marketLogo;

    /**
     * 商品数量
     */
    private Integer goodsNum;

    /**
     * 渠道商绑定数
     */
    private Integer subBindNum;

    /**
     * 销量
     */
    private Integer sellNum;

    /**
     * 销售额
     */
    private Money sellAmount;

    /**
     * 创建人
     */
    private String createUserName;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 市场类型
     */
    private MarketEnum.MarketTypeEnum marketType;
}
