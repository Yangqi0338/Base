package com.newzkl.platform.base.biz.account.model.res;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

/**
 * 渠道商筛选下拉行
 *
 * <p>专供筛选条件下拉框的最小出参, 覆盖 CHANNEL 与 MMT_CHANNEL 两类身份</p>
 */
@Data
public class ChannelDropdownRes {

    /**
     * 渠道商账号ID
     */
    private Long id;
    /**
     * 所属端
     */
    private AccountEnum.Client client;
    /**
     * 渠道商身份
     * @ext 多身份账号按身份展开成多行, 选中后 id + identity 原样回传筛选条件
     */
    private AccountEnum.Identity identity;
    /**
     * 渠道商名称
     */
    private String name;
}
