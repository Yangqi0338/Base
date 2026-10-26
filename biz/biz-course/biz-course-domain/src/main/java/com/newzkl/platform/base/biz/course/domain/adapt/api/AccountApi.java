package com.newzkl.platform.base.biz.course.domain.adapt.api;

/**
 * 用户账号出站端口
 *
 * <p>观看记录与关注讲师两个切片依赖登录用户身份, 经本端口取值</p>
 *
 * @author KC
 */
public interface AccountApi {

    /**
     * 取当前登录用户账号ID
     *
     * @return 账号ID, 未登录返回 null
     */
    Long currentUserId();

    /**
     * 校验用户是否存在
     *
     * @param userId 用户ID
     * @return 是否存在
     */
    boolean existsUser(Long userId);
}
