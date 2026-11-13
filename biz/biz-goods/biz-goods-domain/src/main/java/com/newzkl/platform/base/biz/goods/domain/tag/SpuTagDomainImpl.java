package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 商品标签结果维护实现
 */
@Service
@RequiredArgsConstructor
public class SpuTagDomainImpl implements SpuTagDomain {
    private final SpuTagRepository repository;
    private final SpuRepository spuRepository;

    @Override
    public void maintain(SpuTagDTO tag, boolean hit) {
        ThrowsException.isTrue(tag.getSpuId() == null || tag.getTagCode() == null, SpuErrorCode.TAG_INVALID);
        ThrowsException.isTrue(tag.getTagCode().isDerived(), SpuErrorCode.TAG_DERIVED);
        ThrowsException.isTrue(tag.getEffectiveTime() != null && tag.getExpireTime() != null
                && !tag.getExpireTime().isAfter(tag.getEffectiveTime()), SpuErrorCode.TAG_INVALID);
        ThrowsException.isTrue(tag.getDeliveryDays() != null, SpuErrorCode.TAG_INVALID);
        ThrowsException.isTrue(spuRepository.detail(tag.getSpuId()) == null, SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        if (hit) {
            tag.setEvaluatedTime(LocalDateTime.now());
            repository.upsert(tag);
        } else {
            repository.remove(tag.getSpuId(), tag.getTagCode());
        }
    }

    @Override
    public List<SpuTagDTO> list(List<Long> spuIds) {
        return spuIds.isEmpty() ? List.of() : repository.list(spuIds.stream().distinct().toList());
    }
}
