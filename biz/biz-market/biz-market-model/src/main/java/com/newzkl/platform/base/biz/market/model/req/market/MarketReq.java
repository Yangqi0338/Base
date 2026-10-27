package com.newzkl.platform.base.biz.market.model.req.market;

import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import lombok.Data;

/**
 * 保存市场请求对象
 *
 * @author niu
 * @description: 保存市场请求对象
 * @date
 */
@Data
public class MarketReq {

    /** 主键ID */
    private Long id;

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
     * 分类id
     */
    private Long categoryId;

    /**
     * 市场类型
     */
    private MarketEnum.MarketTypeEnum marketType;

}
