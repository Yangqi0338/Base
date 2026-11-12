package com.newzkl.platform.base.biz.course.model.learning.req;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学习分类新增/编辑入参
 *
 * <p>{@code id} 继承自 {@code BaseReq}, 新增不传, 编辑必传。</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LearningCategoryReq extends BaseReq {

    /**
     * 分类名称
     */
    @NotBlank(message = "分类名称不能为空")
    @Size(max = 6, message = "分类名称最多6个字")
    private String categoryName;

    /**
     * 分类图标URL
     *
     * <p>必填, 建议尺寸 1:1 像素, 大小不超过 1M, 支持 png、jpg、jpeg 格式</p>
     */
    @NotBlank(message = "分类图标不能为空")
    private String iconUrl;

    /**
     * 启用状态
     *
     * @ext 新增/编辑不传默认启用, 传 0 表示停用; 单独启停也可走 changeEnable 端点
     */
    private CommonEnum.YesOrNo isEnabled;
}
