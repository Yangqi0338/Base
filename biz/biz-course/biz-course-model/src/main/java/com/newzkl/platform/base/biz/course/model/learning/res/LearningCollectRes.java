package com.newzkl.platform.base.biz.course.model.learning.res;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 收藏记录出参
 *
 * <p>仓储层收藏记录载体, 领域层组装内容视图时使用</p>
 *
 * @author noah
 */
@Data
public class LearningCollectRes {

    /**
     * 收藏记录主键
     */
    private Long id;

    /**
     * 收藏人账号ID
     */
    private Long userId;

    /**
     * 内容ID
     */
    private Long courseId;

    /**
     * 收藏身份口径
     *
     * @ext AccountEnum.Identity, 学习中心固定 PLATFORM
     */
    private AccountEnum.Identity identity;

    /**
     * 收藏时间
     */
    private LocalDateTime collectTime;
}
