package com.newzkl.platform.base.biz.course.model.course.req;

import com.newzkl.platform.base.biz.course.model.course.enums.LearningChannel;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程基础信息新增/编辑入参
 *
 * <p>价格入参单位为元</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class CourseReq extends BaseReq {

    /**
     * 课程编码
     *
     * <p>新增时由 {@code BusinessType#COURSE} 自动生成, 编辑时不可改。</p>
     */
    private String courseNo;

    /**
     * 课程标题
     */
    @NotBlank(message = "课程标题不能为空")
    @Size(max = 20, message = "课程标题最多30个字")
    private String title;

    /**
     * 课程简介
     */
    @Size(max = 200, message = "课程简介最多300个字")
    private String intro;

    /**
     * 讲师ID, 关联讲师表主键
     */
    @NotNull(message = "讲师ID不能为空")
    private Long lecturerId;

    /**
     * 讲师名称
     *
     * @ext 服务端按 lecturerId 回填的快照, 客户端传值不生效
     */
    private String lecturerName;

    /**
     * 课程分类ID, 关联课程分类表主键
     */
    @NotNull(message = "课程分类ID不能为空")
    private Long categoryId;

    /**
     * 分类名称
     *
     * @ext 服务端按 categoryId 回填的快照, 客户端传值不生效
     */
    private String categoryName;

    /**
     * 原价
     *
     * @ext JSON 入参按元解析
     */
    private Money originalPrice;

    /**
     * 售价
     *
     * @ext JSON 入参按元解析
     */
    private Money sellPrice;

    /**
     * 虚拟购买次数
     */
    private Integer virtualPurchaseCount = 0;

    /**
     * 是否启用
     *
     * @ext 1-启用, 0-禁用
     */
    @NotNull(message = "启用状态不能为空")
    private Integer isEnabled = 1;

    /**
     * 分类ID集合
     *
     * @ext 仅平台学习内容使用, 多选, 入库拼接逗号串; 课程侧单选走 {@code categoryId}, 不读本字段
     */
    private List<Long> categoryIds;

    /**
     * 分类名称集合
     *
     * @ext 服务端按 categoryIds 回填的快照, 客户端传值不生效
     */
    private List<String> categoryNames;

    /**
     * 可见渠道集合
     *
     * @ext 仅平台学习内容使用, 入库以枚举名逗号串存储
     */
    private List<LearningChannel> channels;

    /**
     * 发布时间
     *
     * @ext 仅平台学习内容使用, 新增时为空自动回填当前时间
     */
    private LocalDateTime publishTime;

    /**
     * 排序值
     *
     * @ext 仅平台学习内容使用, 0-999 越大越靠前, 空默认 0; 校验在学习分支内做
     */
    private Integer sortValue;

    /**
     * 封面图URL
     *
     * @ext 仅平台学习内容使用, 课程侧详情经 {@code CourseDetailReq} 维护, 不读本字段
     */
    private String coverImage;

    /**
     * 视频地址
     *
     * @ext 仅平台学习内容使用, 与 details 至少其一非空, 形态按有值推断
     */
    private String videoUrl;

    /**
     * 图文详情
     *
     * @ext 仅平台学习内容使用, 富文本, 与 videoUrl 至少其一非空, 形态按有值推断
     */
    private String details;

    /**
     * 身份口径, 默认 CHANNEL, PLATFORM 为学习中心内容
     */
    private AccountEnum.Identity identity = AccountEnum.Identity.CHANNEL;
}
