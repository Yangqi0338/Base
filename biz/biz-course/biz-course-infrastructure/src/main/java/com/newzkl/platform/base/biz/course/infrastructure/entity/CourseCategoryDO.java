package com.newzkl.platform.base.biz.course.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 课程分类数据对象
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class CourseCategoryDO extends BaseDO {

    /**
     * 分类编码
     */
    @BusinessCode(BusinessType.COURSE_CATEGORY)
    private String categoryCode;

    /**
     * 分类名称
     */
    private String categoryName;

    /**
     * 小标题
     */
    private String subTitle;

    /**
     * 排序值
     * @ext 越小越靠前
     */
    private Integer sort;

    /**
     * 该分类下课程总数
     */
    private Integer courseCount;

    /**
     * 身份
     * @ext 1002 渠道商课程分类, 1 平台学习分类, 两类数据共用本表以此区分(AccountEnum.Identity)
     */
    private AccountEnum.Identity identity;

    /**
     * 分类图标URL
     */
    private String iconUrl;

    /**
     * 是否启用
     */
    private CommonEnum.YesOrNo isEnabled;
}
