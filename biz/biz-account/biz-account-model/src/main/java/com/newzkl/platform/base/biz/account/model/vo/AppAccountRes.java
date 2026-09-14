package com.newzkl.platform.base.biz.account.model.vo;


import com.newzkl.platform.base.biz.account.model.res.AccountRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.util.List;

/**
 * APP用户账号
 *
 * @author fang
 */
@Data
public class AppAccountRes extends AccountRes {

    /**
     * 会员身份槽
     */
    private MemberVO member;

    /**
     * 渠道商身份槽
     */
    private ChannelVO channel;

    /**
     * 是否有店铺
     */
    public boolean isHasStore() {
        return channel != null && channel.getStorePermission() == CommonEnum.YesOrNo.YES;
    };

    /**
     * 是否是供应商
     */
    public boolean isHasChannel() {
        return channel != null;
    };
}