package com.newzkl.platform.base.biz.course.model.learning.req;

import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学习发布人新增/编辑入参
 *
 * <p>{@code id} 继承自 {@code BaseReq}, 新增不传, 编辑必传。</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LearningPublisherReq extends BaseReq {

    /**
     * 发布人名称
     */
    @NotBlank(message = "发布人名称不能为空")
    @Size(max = 6, message = "发布人名称最多6个字")
    private String publisherName;

    /**
     * 发布人头像URL
     *
     * <p>必填, 建议尺寸 1:1 像素, 大小不超过 1M, 支持 png、jpg、jpeg 格式</p>
     */
    @NotBlank(message = "发布人头像不能为空")
    private String avatarUrl;

    /**
     * 是否启用
     *
     * @ext 1-启用, 0-禁用
     */
    @NotNull(message = "启用状态不能为空")
    private Integer isEnabled;
}
