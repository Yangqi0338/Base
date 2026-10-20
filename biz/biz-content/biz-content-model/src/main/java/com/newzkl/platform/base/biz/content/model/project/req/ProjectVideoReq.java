package com.newzkl.platform.base.biz.content.model.project.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 项目视频请求对象
 *
 * @author KC
 */
@Data
public class ProjectVideoReq {

    /**
     * 主键
     *
     * <p>为空表示新增视频, 非空表示更新既有视频。</p>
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

    /**
     * 视频额外信息
     */
    private String extra;
}
