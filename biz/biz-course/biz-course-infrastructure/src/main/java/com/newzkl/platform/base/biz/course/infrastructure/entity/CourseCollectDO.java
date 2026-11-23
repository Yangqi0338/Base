package com.newzkl.platform.base.biz.course.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * 学习内容收藏持久化对象
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "course_collect", autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_user_course", type = IndexTypeEnum.UNIQUE, fields = {"userId", "courseId", "delFlag"}),
})
public class CourseCollectDO extends BaseDO {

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
     * @ext 1 平台学习中心收藏, 1002 渠道商课程收藏, 两类数据共用本表以此区分(AccountEnum.Identity)
     */
    private AccountEnum.Identity identity;
}
