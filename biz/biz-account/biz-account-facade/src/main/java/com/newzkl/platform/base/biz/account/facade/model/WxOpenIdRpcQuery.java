package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 按账号查微信 openId 入参
 *
 * @author KC
 */
@Data
public class WxOpenIdRpcQuery implements Serializable {

    /**
     * 账号ID
     *
     * @ext 与身份表主键同值
     */
    private Long accountId;

    /**
     * 身份
     *
     * @ext 为空时 member 优先、channel 兜底
     */
    private AccountEnum.Identity identity;

    /**
     * 构造查微信 openId 入参
     *
     * @param accountId 账号ID
     * @param identity  身份, 可空
     * @return 查询入参
     */
    public static WxOpenIdRpcQuery of(Long accountId, AccountEnum.Identity identity) {
        WxOpenIdRpcQuery query = new WxOpenIdRpcQuery();
        query.setAccountId(accountId);
        query.setIdentity(identity);
        return query;
    }
}
