package com.newzkl.platform.base.biz.auth.model.oauth.req;

import com.newzkl.platform.base.common.ddd.model.auth.OauthUserId;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 切换登录端请求参数
 *
 * @author muc_fang
 * @date 2024/2/22 11:22
 */
@Data
public class ToggleClientReq extends BaseReq {
    /**
     * 端
     */
    @NotNull
    private AccountEnum.Client client;

    /**
     * 账号id
     */
    @OauthUserId
    private Long accountId;

}
