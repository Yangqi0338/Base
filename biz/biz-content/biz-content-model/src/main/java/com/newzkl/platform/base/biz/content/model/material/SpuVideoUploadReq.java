package com.newzkl.platform.base.biz.content.model.material;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 商品短视频上传请求
 *
 * <p>媒体类型与来源由服务端固定为视频、商品短视频, 前端无需也不允许指定;
 * 条目字段与普通素材上传一致</p>
 *
 * @author KC
 */
@Data
public class SpuVideoUploadReq {

    /**
     * 视频条目列表
     * @ext 单次最多 5 条, 精确上限由领域层按视频类型判定
     */
    @NotEmpty
    @Size(max = 5)
    @Valid
    private List<MaterialUploadItemReq> items;
}
