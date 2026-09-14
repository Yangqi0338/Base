package com.newzkl.platform.base.biz.order.model.req;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * @author sijiwang
 */
@Data
@Accessors(chain = true)
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class MemberOrderCreateCommand {
    /**
     * 门店ID
     */
    private Long storeId;

    private String storeName;

    /**
     * 门店头像
     */
    private String storeHead;

    /**
     * 账号id(account.id)
     */
    private Long accountId;

    private String userName;

    private String nickName;

    /**
     * @param storeId 门店ID
     */
    public MemberOrderCreateCommand(Long storeId,Long accountId) {
        this.storeId = storeId;
        this.accountId = accountId;
    }
}