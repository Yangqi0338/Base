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
 * 商品标题生成请求
 *
 * <p>前端传入商品图片链接与补充要求, 后端组装多模态提示词调用 AI 生成 3 条标题</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiProductGenerateReq {

    /**
     * 商品图片链接列表
     * @ext 需公网可访问的 OSS 链接, 按多模态图片输入
     */
    @NotEmpty(message = "imageUrls 不能为空")
    @Size(max = 9, message = "imageUrls 最多 9 张")
    private List<@NotBlank(message = "图片链接不能为空")
            @Size(max = 1000, message = "图片链接过长")
            @Pattern(regexp = "^https?://\\S+$", message = "图片链接格式不正确") String> imageUrls;

    /**
     * 补充要求
     * @ext 可空; 为空时按图片中的商品主体、品类、材质、风格与使用场景提炼卖点
     */
    @Size(max = 1000, message = "prompt 最多 1000 字")
    private String prompt;

    /**
     * 关联商品主键
     * @ext 选填; 用于生成商品维度的动态展示
     */
    private Long spuId;
}
