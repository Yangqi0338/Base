package com.newzkl.platform.base.biz.course.model.learning.query;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 收藏内容分页查询
 *
 * <p>userId 与 identity 由服务端按登录态覆写, 客户端传值不生效</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LearningCollectQuery extends BizPageQuery {

    /**
     * 收藏身份口径
     *
     * @ext AccountEnum.Identity, 学习中心固定 PLATFORM
     */
    private AccountEnum.Identity identity;
}
