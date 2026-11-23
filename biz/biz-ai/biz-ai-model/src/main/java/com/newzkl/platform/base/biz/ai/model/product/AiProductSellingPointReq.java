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
 * 商品卖点生成请求
 *
 * <p>前端传入商品图片链接与商品主标题, 后端组装多模态提示词调用 AI 生成卖点短标签</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiProductSellingPointReq {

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
     * 商品主标题
     * @ext 必填, 作为卖点提炼的主体与品类线索
     */
    @NotBlank(message = "mainTitle 不能为空")
    @Size(max = 200, message = "mainTitle 最多 200 字")
    private String mainTitle;
}
