package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.common.ddd.facade.FacadePageQuery;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 渠道商查询入参
 *
 * @author KC
 */
@Data
public class ChannelRpcQuery extends FacadePageQuery {

    /**
     * 渠道商名称
     *
     * @ext 模糊匹配
     */
    private String channelName;

    /**
     * 渠道商状态
     */
    private ChannelEnum.State state;
}
