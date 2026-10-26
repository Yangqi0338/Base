package com.newzkl.platform.base.biz.market.model.req.market;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.util.List;

/**
 * 查询市场用户请求对象
 *
 * @author niu
 * @description: 查询市场用户请求对象
 * @date
 */
@Data
public class MarketUserReq {

    /**
     * 市场id
     */
    private Long marketId;

    /**
     * 绑定身份类型
     */
    private AccountEnum.Identity bindType;

    /**
     * 用户id
     */
    private List<Long> userIds;


    /**
     * 渠道商模糊搜索名称/账号
     */
    private String username;

}
