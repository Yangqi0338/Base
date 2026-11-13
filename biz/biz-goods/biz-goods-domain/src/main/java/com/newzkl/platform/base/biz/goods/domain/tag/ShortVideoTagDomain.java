package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.MaterialVideoApi;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Objects;

/**
 * 商品短视频标签派生
 */
@Service
@RequiredArgsConstructor
public class ShortVideoTagDomain {
    private final MaterialVideoApi materialVideoApi;

    /**
     * 批量派生存在短视频关联的 SPU 标签
     *
     * @param spuIds 平台商品主键
     * @return 短视频标签，空输入不查询
     */
    public List<SpuTagDTO> derive(List<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return List.of();
        }
        return materialVideoApi.spuIdsWithVideos(spuIds).stream()
                .filter(Objects::nonNull)
                .distinct()
                .map(spuId -> {
                    SpuTagDTO tag = new SpuTagDTO();
                    tag.setSpuId(spuId);
                    tag.setTagCode(SpuTagDefinition.SHORT_VIDEO);
                    return tag;
                }).toList();
    }
}
