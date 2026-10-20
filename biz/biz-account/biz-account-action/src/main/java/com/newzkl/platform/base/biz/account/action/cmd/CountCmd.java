package com.newzkl.platform.base.biz.account.action.cmd;

import com.newzkl.platform.base.common.ddd.model.auth.OauthUserId;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import lombok.Data;

import java.util.List;

/**
 * 统计/适配接口入参命令集
 *
 * @author KC
 */
public class CountCmd {

    /**
     * 角色详情入参
     *
     * @author KC
     */
    @Data
    public static class UserAccount extends BaseReq {

        /**
         * 身份列表
         */
        private List<AccountEnum.Identity> identityList;

        /**
         * 账号 ID
         */
        @OauthUserId
        private Long accountId;
    }
}
