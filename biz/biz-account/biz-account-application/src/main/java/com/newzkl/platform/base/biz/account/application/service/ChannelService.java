package com.newzkl.platform.base.biz.account.application.service;

import com.newzkl.platform.base.biz.account.model.req.ChannelReq;

/**
 * 渠道商应用服务
 *
 * @author KC
 */
public interface ChannelService {

    /**
     * 渠道商保存（新增或修改）
     *
     * <p>根据 id 是否为空判断新增还是修改：</p>
     * <ul>
     *   <li>id 为 null：新增模式，调用注册服务创建账号</li>
     *   <li>id 不为 null：修改模式，更新渠道商信息</li>
     * </ul>
     *
     * @param channelReq 渠道商保存请求
     * @return 账号 ID
     */
    Long channelSave(ChannelReq channelReq);
}
