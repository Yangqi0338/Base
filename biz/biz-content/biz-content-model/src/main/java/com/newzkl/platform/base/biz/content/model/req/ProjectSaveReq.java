package com.newzkl.platform.base.biz.content.model.req;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.check.UpdateCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertFalse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 项目保存请求对象
 *
 * @author KC
 */
@Data
public class ProjectSaveReq {

    /**
     * 主键 (编辑时必填)
     */
    @NotNull(message = "id不能为空", groups = UpdateCommand.class)
    private Long id;

    /**
     * 名称
     */
    @NotBlank(message = "名称不能为空")
    @Size(max = 20, message = "名称超过20个字符上限")
    private String name;

    /**
     * 简介
     */
    @NotBlank(message = "简介不能为空")
    @Size(max = 20, message = "简介超过20个字符上限")
    private String desc;

    /**
     * 省编码
     */
    @NotNull(message = "省份编码不能为空")
    private Integer province;

    /**
     * 省名称
     */
    private String provinceName;

    /**
     * 市编码
     */
    @NotNull(message = "城市编码不能为空")
    private Integer city;

    /**
     * 市名称
     */
    private String cityName;

    /**
     * 区编码
     */
    private Integer area;

    /**
     * 区名称
     */
    private String areaName;

    /**
     * 合作金额
     */
    @NotNull(message = "合作金额不能为空")
    private Money basicAmount;

    /**
     * 标签 (最多 5 个, 每个最多 4 字符)
     */
    @Size(max = 5, message = "未设置标签或超过五个上限")
    private List<String> flags;

    /**
     * 详情
     */
    @NotBlank(message = "详情不能为空")
    private String detail;

    /**
     * 是否意向
     *
     * <p>意向态由 interest 端点维护。</p>
     */
    private Boolean isInterest;

    /**
     * 视频列表 (最多 10 个)
     * @ext null 表示不改动视频，空列表表示清空
     */
    @Size(max = 10, message = "未设置视频或超过十个上限")
    @Valid
    private List<ProjectVideoReq> videoList;

    /**
     * 校验标签字符数上限
     *
     * @return 存在超过 4 字符的标签时返回 true (触发校验失败)
     */
    @AssertFalse(message = "标签每个最多四个字符")
    public boolean isCheckCharNum() {
        return flags != null && flags.stream().anyMatch(it -> StrUtil.length(it) > 4);
    }

    /**
     * 项目视频请求
     */
    @Data
    public static class ProjectVideoReq {

        /**
         * 素材 ID，新上传视频为空
         */
        private Long id;

        /**
         * 名称
         */
        @NotBlank(message = "视频名称不能为空")
        @Size(max = 4, message = "视频名称超过4个字符上限")
        private String name;

        /**
         * 视频地址
         */
        @NotBlank(message = "视频地址不能为空")
        private String url;

        /**
         * 顺序
         *
         * <p>由服务端按列表次序从 0 重排, 入参值不生效。</p>
         */
        private Integer index;
    }
}
