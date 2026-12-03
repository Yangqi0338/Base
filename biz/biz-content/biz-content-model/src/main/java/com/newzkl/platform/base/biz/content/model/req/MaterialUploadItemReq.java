package com.newzkl.platform.base.biz.content.model.req;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 素材上传条目
 *
 * <p>前端直传平台存储后提交的素材信息, 后端不接收文件流</p>
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialUploadItemReq {

    /**
     * 素材地址
     * @ext 必须是平台存储域的地址, 后端回读校验后才入库
     */
    @NotBlank
    @Size(max = 512)
    private String url;

    /**
     * 素材展示名
     * @ext 为空时后端取地址末段文件名, 同账号重名自动加后缀
     */
    @Size(max = 255)
    private String name;

    /**
     * 素材描述
     */
    @Size(max = 1000)
    private String description;

    /**
     * 文件格式
     * @ext 扩展名口径, 如 jpg / png / mp4
     */
    @Size(max = 16)
    private String format;

    /**
     * 文件大小(字节)
     * @ext 前端上报值仅作参考, 实际以服务端回读结果为准
     */
    private Long sizeBytes;

    /**
     * 宽(像素)
     */
    private Integer width;

    /**
     * 高(像素)
     */
    private Integer height;

    /**
     * 视频时长(毫秒)
     * @ext 图片为空
     */
    private Integer durationMs;

    /**
     * 视频封面地址
     * @ext 图片为空
     */
    @Size(max = 512)
    private String coverUrl;

    /**
     * 渠道视频展示商品名
     * @ext 按素材与 SPU 关系保存，编辑未传时保留原值
     */
    @Size(max = 255)
    private String videoShowSpuName;

    /**
     * 使用场景
     * @ext 编辑未传时保留原值
     */
    private AiEnum.PromptCategory scene;
}