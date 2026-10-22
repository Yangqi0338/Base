package com.newzkl.platform.base.biz.content.model.material;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 素材编辑请求
 *
 * <p>素材号和地址必填，账号、来源与媒体类型不可修改，同地址编辑时未传的媒体信息保留原值，
 * 更换地址时重新提交媒体信息，视频必须提交新时长；封面传空串表示清空</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialEditReq extends MaterialUploadItemReq {

    /**
     * 素材业务号
     */
    @NotBlank
    @Size(max = 64)
    private String materialNo;
}
