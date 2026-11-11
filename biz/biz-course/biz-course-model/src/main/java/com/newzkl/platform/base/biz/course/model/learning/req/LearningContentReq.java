package com.newzkl.platform.base.biz.course.model.learning.req;

import com.newzkl.platform.base.biz.course.model.course.enums.LearningChannel;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 学习内容新增/编辑入参
 *
 * <p>{@code id} 继承自 {@code BaseReq}, 新增不传, 编辑必传; 内容不区分图文/视频形态, 正文富文本必填。</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LearningContentReq extends BaseReq {

    /**
     * 内容标题
     */
    @NotBlank(message = "内容标题不能为空")
    @Size(min = 10, max = 50, message = "内容标题需为10-50个字")
    private String title;

    /**
     * 内容摘要
     */
    @NotBlank(message = "内容摘要不能为空")
    @Size(min = 10, max = 200, message = "内容摘要需为10-200个字")
    private String summary;

    /**
     * 内容分类ID集合
     *
     * <p>多选, 必填</p>
     */
    @NotEmpty(message = "内容分类不能为空")
    private List<Long> categoryIds;

    /**
     * 发布人ID
     */
    @NotNull(message = "发布人不能为空")
    private Long publisherId;

    /**
     * 发布渠道集合
     *
     * @ext 多选, 枚举值见 {@link LearningChannel}
     */
    @NotEmpty(message = "发布渠道不能为空")
    private List<LearningChannel> channels;

    /**
     * 封面图URL
     */
    @NotBlank(message = "封面图不能为空")
    private String coverImage;

    /**
     * 发布时间
     *
     * <p>选填, 为空时服务端回填当前时间</p>
     */
    private LocalDateTime publishTime;

    /**
     * 排序值
     *
     * <p>选填, 1-999 正整数, 未填按 0 处理, 数值越大排序越靠前</p>
     */
    @Min(value = 0, message = "排序值需为1-999")
    @Max(value = 999, message = "排序值需为1-999")
    private Integer sortValue;

    /**
     * 正文内容
     *
     * <p>富文本, 必填</p>
     */
    @NotBlank(message = "正文内容不能为空")
    private String details;
}
