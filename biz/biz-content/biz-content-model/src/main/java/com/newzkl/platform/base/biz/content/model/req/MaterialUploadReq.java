package com.newzkl.platform.base.biz.content.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 素材上传请求
 *
 * <p>图片与视频共用同一上传入口, 批量上限由媒体类型对应的配置决定</p>
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialUploadReq {

    /**
     * 媒体类型
     */
    @NotNull
    private MaterialEnum.MediaType mediaType;

    /**
     * 素材条目列表
     * @ext 图片单次最多 20 条, 视频最多 5 条, 精确上限由领域层按媒体类型判定
     */
    @NotEmpty
    @Size(max = 20)
    @Valid
    private List<MaterialUploadItemReq> items;

    /**
     * 素材业务类型
     * @ext 普通素材为空; 商品短视频/项目视频由专用入口固定
     */
    private MaterialEnum.BizType bizType;

    /**
     * 来源业务号
     * @ext AI 生成素材上传时填生成任务号, 为空即按本地上传登记
     */
    @Size(max = 64)
    private String sourceBizNo;

    /**
     * 目标文件夹
     * @ext 仅普通素材生效; 为空落默认文件夹
     */
    private Long folderId;
}