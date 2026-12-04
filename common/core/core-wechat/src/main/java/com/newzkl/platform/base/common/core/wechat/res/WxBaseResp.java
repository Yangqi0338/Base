package com.newzkl.platform.base.common.core.wechat.res;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 通用微信响应基类（errcode/errmsg，所有 Resp 均继承）
 *
 * @author KC
 */
@Data
@EqualsAndHashCode
public class WxBaseResp {

    /**
     * 错误码，0 或缺失为成功
     */
    protected Integer errcode;

    /**
     * 错误信息
     */
    protected String errmsg;
}
