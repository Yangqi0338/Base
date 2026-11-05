package com.newzkl.platform.base.biz.content.model.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 按素材号列表定位的请求
 *
 * <p>承载以多条素材业务号为入参的批量动作, 重复业务号按一条处理</p>
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialNoListReq {

    /**
     * 素材业务号列表
     * @ext 单次最多 100 条
     */
    @NotEmpty
    @Size(max = 100)
    private List<@NotBlank @Size(max = 64) String> materialNoList;
}
