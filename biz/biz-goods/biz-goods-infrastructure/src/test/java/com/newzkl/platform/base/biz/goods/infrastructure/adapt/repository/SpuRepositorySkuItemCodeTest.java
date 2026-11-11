package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.goods.infrastructure.dao.SkuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SkuDO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

/**
 * SKU 外部商品编码仓储映射测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SKU 外部商品编码仓储映射")
class SpuRepositorySkuItemCodeTest {

    @Mock
    private SpuDAO spuDAO;

    @Mock
    private SkuDAO skuDAO;

    @InjectMocks
    private SpuRepositoryImpl spuRepository;

    @Test
    @DisplayName("批量创建: DTO 顶层编码映射到 DO")
    @SuppressWarnings("unchecked")
    void skuListSave_shouldMapItemCode() throws ReflectiveOperationException {
        SkuDTO sku = new SkuDTO();
        SkuDTO.class.getDeclaredField("itemCode").set(sku, "MERCHANT-001");

        spuRepository.skuListSave(List.of(sku));

        ArgumentCaptor<List<SkuDO>> captor = ArgumentCaptor.forClass(List.class);
        verify(skuDAO).insert(captor.capture());
        SkuDO saved = captor.getValue().get(0);
        assertEquals("MERCHANT-001", SkuDO.class.getDeclaredField("itemCode").get(saved));
    }
}
