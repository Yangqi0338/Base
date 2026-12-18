package com.newzkl.platform.base.biz.auth.model.oauth.req;

import com.fasterxml.jackson.databind.util.StdConverter;
import com.newzkl.platform.base.common.core.model.enums.EnumMatcher;
import com.newzkl.platform.base.common.ddd.model.enums.auth.AuthEnum;

/** 来源可省略，但不能将未知值按未提供来源处理。 */
public class ChannelSourceConverter extends StdConverter<String, AuthEnum.ChannelSource> {
    @Override
    public AuthEnum.ChannelSource convert(String value) {
        if (EnumMatcher.match(AuthEnum.ChannelSource.class, value) instanceof AuthEnum.ChannelSource source) {
            return source;
        }
        throw new IllegalArgumentException("无效的注册渠道来源");
    }
}
