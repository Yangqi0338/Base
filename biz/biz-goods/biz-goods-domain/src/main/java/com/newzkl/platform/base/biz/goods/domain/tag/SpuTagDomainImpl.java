package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商品标签结果维护实现
 */
@Service
@RequiredArgsConstructor
public class SpuTagDomainImpl implements SpuTagDomain {
    /**
     * 单次批量写入的标签行上限
     */
    private static final int UPSERT_BATCH_SIZE = 500;

    private final SpuTagRepository repository;
    private final SpuRepository spuRepository;

    @Override
    public void maintainBatch(List<SpuTagDTO> tags) {
        if (tags.isEmpty()) {
            return;
        }
        tags.forEach(SpuTagDomainImpl::validate);
        SpuQuery query = new SpuQuery();
        query.setIdList(tags.stream().map(SpuTagDTO::getSpuId).distinct().toList());
        Set<Long> existing = spuRepository.listSelect(query).stream()
                .map(SpuDTO::getId)
                .collect(Collectors.toSet());
        for (SpuTagDTO tag : tags) {
            ThrowsException.isTrue(!existing.contains(tag.getSpuId()), SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        }
        LocalDateTime now = LocalDateTime.now();
        for (SpuTagDTO tag : tags) {
            tag.setEvaluatedTime(now);
        }
        for (int from = 0; from < tags.size(); from += UPSERT_BATCH_SIZE) {
            int to = Math.min(from + UPSERT_BATCH_SIZE, tags.size());
            repository.upsertBatch(tags.subList(from, to));
        }
    }

    @Override
    public void removeBatch(SpuTagDefinition code, List<Long> spuIds) {
        ThrowsException.isTrue(code == null || code.isDerived(), SpuErrorCode.TAG_DERIVED);
        if (!spuIds.isEmpty()) {
            repository.removeBatch(code, spuIds.stream().distinct().toList());
        }
    }

    private static void validate(SpuTagDTO tag) {
        ThrowsException.isTrue(tag.getSpuId() == null || tag.getTagCode() == null, SpuErrorCode.TAG_INVALID);
        ThrowsException.isTrue(tag.getTagCode().isDerived(), SpuErrorCode.TAG_DERIVED);
        ThrowsException.isTrue(tag.getEffectiveTime() == null || tag.getExpireTime() == null,
                SpuErrorCode.TAG_INVALID);
        ThrowsException.isTrue(!tag.getExpireTime().isAfter(tag.getEffectiveTime()), SpuErrorCode.TAG_INVALID);
        ThrowsException.isTrue(tag.getDeliveryDays() != null, SpuErrorCode.TAG_INVALID);
    }

    @Override
    public List<SpuTagDTO> list(List<Long> spuIds) {
        return spuIds.isEmpty() ? List.of() : repository.list(spuIds.stream().distinct().toList());
    }

    @Override
    public List<SpuTagDTO> listByCodes(List<SpuTagDefinition> codes) {
        return codes.isEmpty() ? List.of() : repository.listByCodes(codes);
    }
}
