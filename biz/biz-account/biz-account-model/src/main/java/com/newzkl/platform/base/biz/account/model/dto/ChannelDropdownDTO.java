package com.newzkl.platform.base.biz.account.model.dto;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

/**
 * 渠道商下拉行
 *
 * <p>channel join account 的查询行, identityList 为原始逗号串, 由 domain 拆串展开成按身份的出参行</p>
 */
@Data
public class ChannelDropdownDTO {

    /**
     * 渠道商账号ID
     */
    private Long id;
    /**
     * 所属端
     */
    private AccountEnum.Client client;
    /**
     * 身份串
     * @ext account.identity_list 原始值, 逗号分隔 identity code, 如 {@code 1002,1004}
     */
    private String identityList;
    /**
     * 渠道商名称
     */
    private String name;
}
