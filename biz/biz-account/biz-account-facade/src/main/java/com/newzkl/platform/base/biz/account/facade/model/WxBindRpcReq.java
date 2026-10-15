package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 微信绑定回写入参
 *
 * @author KC
 */
@Data
public class WxBindRpcReq implements Serializable {

    /**
     * 身份
     *
     * @ext 仅 MEMBER / CHANNEL 回写, 其余身份不处理
     */
    private AccountEnum.Identity identity;

    /**
     * 账号ID
     *
     * @ext 与身份表主键同值
     */
    private Long accountId;

    /**
     * 微信 openId
     */
    private String openId;

    /**
     * 微信 unionId
     */
    private String unionId;

    /**
     * 构造微信绑定回写入参
     *
     * @param identity  身份
     * @param accountId 账号ID
     * @param openId    微信 openId
     * @param unionId   微信 unionId
     * @return 绑定入参
     */
    public static WxBindRpcReq of(AccountEnum.Identity identity, Long accountId, String openId, String unionId) {
        WxBindRpcReq req = new WxBindRpcReq();
        req.setIdentity(identity);
        req.setAccountId(accountId);
        req.setOpenId(openId);
        req.setUnionId(unionId);
        return req;
    }
}
