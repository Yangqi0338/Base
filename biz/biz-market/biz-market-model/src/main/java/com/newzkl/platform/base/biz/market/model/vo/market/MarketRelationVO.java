package com.newzkl.platform.base.biz.market.model.vo.market;

import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 市场与渠道商的关联关系。
 */
@Data
public class MarketRelationVO extends BaseRes {

    /** 渠道商名称 */
    private String userName;

    /** 渠道商头像 */
    private String headImg = "https://zztp.zzxyg88.com/app/apptx.png";

    /** 当前是否绑定市场 */
    public boolean isBound(){
        return bindTime != null;
    };

    /** 当前绑定时间 */
    private LocalDateTime bindTime;
}
