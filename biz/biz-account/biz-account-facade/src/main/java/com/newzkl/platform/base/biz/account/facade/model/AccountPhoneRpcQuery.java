package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 按手机号查询账号入参
 *
 * @author Reach
 */
@Data
public class AccountPhoneRpcQuery implements Serializable {

    /**
     * 手机号
     */
    private String phone;

    /**
     * 所属端，为空时跨端查询
     */
    private AccountEnum.Client client;

    /**
     * 构造按手机号查询账号入参
     *
     * @param phone 手机号
     * @return 查询入参
     */
    public static AccountPhoneRpcQuery of(String phone) {
        AccountPhoneRpcQuery query = new AccountPhoneRpcQuery();
        query.setPhone(phone);
        return query;
    }

    /**
     * 构造按手机号查询账号入参
     *
     * @param phone  手机号
     * @param client 所属端，可为空
     * @return 查询入参
     */
    public static AccountPhoneRpcQuery of(String phone, AccountEnum.Client client) {
        AccountPhoneRpcQuery query = of(phone);
        query.setClient(client);
        return query;
    }
}
