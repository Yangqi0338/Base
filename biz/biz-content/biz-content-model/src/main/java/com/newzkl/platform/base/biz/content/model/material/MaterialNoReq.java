package com.newzkl.platform.base.biz.content.model.material;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 按素材号定位的请求
 *
 * <p>承载以素材业务号为入参的动作, 后续同类动作复用本模型</p>
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialNoReq {

    /**
     * 素材业务号
     */
    @NotBlank
    @Size(max = 64)
    private String materialNo;
}