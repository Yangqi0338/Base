package com.newzkl.platform.base.biz.ai.model.product;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商品副标题与参数生成请求
 *
 * <p>前端传入商品图、吊牌图与商品主标题, 后端识别后返回可自动填表的建议, 不落库</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiProductSubtitleParamsReq {

    /**
     * 商品图片链接列表
     * @ext 必填, 1~9 张, 需公网可访问的 OSS 链接
     */
    @NotEmpty(message = "imageUrls 不能为空")
    @Size(max = 9, message = "imageUrls 最多 9 张")
    private List<@NotBlank(message = "商品图片链接不能为空")
            @Size(max = 1000, message = "商品图片链接过长")
            @Pattern(regexp = "^https?://\\S+$", message = "商品图片链接格式不正确") String> imageUrls;

    /**
     * 吊牌图片链接列表
     * @ext 可空, 最多 5 张, 用于识别品牌、成分、产地、执行标准等文字信息
     */
    @Size(max = 5, message = "tagImageUrls 最多 5 张")
    private List<@NotBlank(message = "吊牌图片链接不能为空")
            @Size(max = 1000, message = "吊牌图片链接过长")
            @Pattern(regexp = "^https?://\\S+$", message = "吊牌图片链接格式不正确") String> tagImageUrls;

    /**
     * 商品主标题
     * @ext 必填, 作为副标题的补充基准与参数识别线索
     */
    @NotBlank(message = "mainTitle 不能为空")
    @Size(max = 200, message = "mainTitle 最多 200 字")
    private String mainTitle;
}
