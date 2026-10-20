package com.newzkl.platform.base.biz.order.domain.adapt.api;
import com.newzkl.platform.base.common.ddd.facade.HuiFuPurseInfo;

/**
 * 账户钱包出站端口
 *
 * @author KC
 */
public interface PurseApi {

    /**
     * 查询渠道商汇付钱包信息
     *
     * @param channelId 渠道商ID
     * @return 汇付钱包信息
     */
    HuiFuPurseInfo queryHuiFuPurse(Long channelId);
}
