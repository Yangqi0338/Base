package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 查等级权益配置入参
 *
 * @author KC
 */
@Data
public class LevelPermissionRpcQuery implements Serializable {

    /**
     * 身份
     */
    private AccountEnum.Identity identity;

    /**
     * 等级
     */
    private Integer level;

    /**
     * 构造查等级权益配置入参
     *
     * @param identity 身份
     * @param level    等级
     * @return 查询入参
     */
    public static LevelPermissionRpcQuery of(AccountEnum.Identity identity, Integer level) {
        LevelPermissionRpcQuery query = new LevelPermissionRpcQuery();
        query.setIdentity(identity);
        query.setLevel(level);
        return query;
    }
}
