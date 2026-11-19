package com.newzkl.platform.base.biz.content.model.req.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 商品短视频解绑请求
 *
 * @param materialNo 素材业务号
 * @param spuIdList 待解绑商品主键列表
 * @author KC
 */
public record SpuVideoUnbindCommand(@NotBlank
                                    @Size(max = 64)
                                    String materialNo,
                                    @NotEmpty(message = "解绑商品不能为空")
                                    List<Long> spuIdList
) {
}
