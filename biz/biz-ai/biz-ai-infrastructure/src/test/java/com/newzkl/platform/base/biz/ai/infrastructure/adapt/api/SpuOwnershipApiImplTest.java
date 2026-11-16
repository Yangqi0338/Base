package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SpuOwnershipApiImplTest {

    private final ISpuFacade spuFacade = mock(ISpuFacade.class);
    private final SpuOwnershipApiImpl api = new SpuOwnershipApiImpl();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(api, "spuFacade", spuFacade);
    }

    @Test
    void acceptsOwnedSpu() {
        when(spuFacade.spu(9L)).thenReturn(spu(9L, 7L));

        assertThatCode(() -> api.requireOwned(7L, 9L)).doesNotThrowAnyException();
    }

    @Test
    void rejectsMissingSpu() {
        assertThatThrownBy(() -> api.requireOwned(7L, 9L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("商品不存在或不属于当前账号");
    }

    @Test
    void rejectsForeignSpu() {
        when(spuFacade.spu(9L)).thenReturn(spu(9L, 8L));

        assertThatThrownBy(() -> api.requireOwned(7L, 9L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("商品不存在或不属于当前账号");
    }

    private static ApiSpuVO spu(Long id, Long accountId) {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(id);
        spu.setAccountId(accountId);
        return spu;
    }
}
