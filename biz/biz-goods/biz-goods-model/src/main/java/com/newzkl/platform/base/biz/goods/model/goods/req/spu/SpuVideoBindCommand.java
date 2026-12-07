package com.newzkl.platform.base.biz.goods.model.goods.req.spu;

import com.newzkl.platform.base.common.ddd.model.vo.MaterialInfo;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * SPU 素材视频追加绑定命令
 */
@Data
public class SpuVideoBindCommand {

    /**
     * SPU 主键
     */
    @NotNull(message = "spuId?")
    private Long spuId;

    /**
     * 素材视频列表，空列表不修改绑定
     */
    @NotNull(message = "video?")
    private List<@NotNull(message = "视频素材不能为空") MaterialInfo> video;
}
