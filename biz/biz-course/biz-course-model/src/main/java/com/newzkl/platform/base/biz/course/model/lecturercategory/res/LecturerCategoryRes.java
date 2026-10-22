package com.newzkl.platform.base.biz.course.model.lecturercategory.res;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 讲师分类出参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LecturerCategoryRes extends BaseRes {
    /**
     * 分类名称
     */
    private String categoryName;
    /**
     * 图标URL
     */
    private String iconUrl;
    /**
     * 是否启用: 1-启用, 0-禁用
     */
    private CommonEnum.YesOrNo isEnabled;
}
