package com.newzkl.platform.base.biz.content.model.project.req;

import com.newzkl.platform.base.biz.content.model.material.MaterialUploadItemReq;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 项目视频上传请求
 *
 * <p>一次登记一条视频素材并绑定到指定项目; 媒体类型、来源、业务类型由服务端固定为
 * 视频/本地上传/项目视频</p>
 *
 * @author KC
 */
@Data
public class ProjectVideoUploadReq {

    /**
     * 项目主键
     */
    @NotNull(message = "项目主键不能为空")
    private Long projectId;

    /**
     * 视频条目
     */
    @NotNull(message = "视频条目不能为空")
    @Valid
    private MaterialUploadItemReq item;

    /**
     * 项目视频展示名
     * @ext 为空取素材名
     */
    @Size(max = 255)
    private String name;

    /**
     * 项目视频扩展信息
     */
    @Size(max = 1024)
    private String extra;
}
