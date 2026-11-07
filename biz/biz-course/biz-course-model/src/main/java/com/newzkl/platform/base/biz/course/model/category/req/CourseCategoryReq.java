package com.newzkl.platform.base.biz.course.model.category.req;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.Size;

/**
 * 课程分类新增/编辑入参
 *
 * <p>{@code id} 继承自 {@code BaseReq}。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class CourseCategoryReq extends BaseReq {

    /**
     * 分类编码
     *
     * <p>新增时由 {@code BusinessType#COURSE_CATEGORY} 自动生成, 编辑时不可改。</p>
     */
    private String categoryCode;

    /**
     * 分类名称
     */
    @NotBlank(message = "分类名称不能为空")
    @Size(max = 6, message = "分类名称最多6个字")
    private String categoryName;

    /**
     * 小标题
     */
    @Size(max = 15, message = "小标题最多15个字")
    private String subTitle;

    /**
     * 排序值, 值越小越靠前
     */
    private Integer sort = 0;

    /**
     * 是否启用
     *
     * @ext 1-启用, 0-禁用
     */
    @NotNull(message = "启用状态不能为空")
    private CommonEnum.YesOrNo isEnabled = CommonEnum.YesOrNo.YES;

    /**
     * 分类图标URL
     *
     * @ext 仅平台学习分类使用, 课程分类不填
     */
    private String iconUrl;

    /**
     * 身份口径, 默认 CHANNEL, PLATFORM 为学习中心分类
     */
    private AccountEnum.Identity identity = AccountEnum.Identity.CHANNEL;
}
