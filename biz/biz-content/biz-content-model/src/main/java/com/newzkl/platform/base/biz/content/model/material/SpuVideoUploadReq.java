package com.newzkl.platform.base.biz.content.model.material;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 商品短视频上传请求
 *
 * <p>一次只登记一条短视频素材, 并同时建立与多个 SPU 的关联;
 * 媒体类型、来源、业务类型由服务端固定为视频/本地上传/商品短视频</p>
 *
 * @author KC
 */
@Data
public class SpuVideoUploadReq {

    /**
     * 视频条目
     */
    @NotNull(message = "视频条目不能为空")
    @Valid
    private MaterialUploadItemReq item;

    /**
     * 关联 SPU 主键列表 (可多选)
     */
    @NotEmpty(message = "关联商品不能为空")
    private List<Long> spuIdList;
}
