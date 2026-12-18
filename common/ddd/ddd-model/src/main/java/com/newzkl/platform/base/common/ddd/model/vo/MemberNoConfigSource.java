package com.newzkl.platform.base.common.ddd.model.vo;

/** 由系统域提供字典中的会员号规则，供定时刷新使用。 */
@FunctionalInterface
public interface MemberNoConfigSource {
    MemberNoConfig load();
}
