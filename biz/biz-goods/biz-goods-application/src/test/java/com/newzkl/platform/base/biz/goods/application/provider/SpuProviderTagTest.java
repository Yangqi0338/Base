package com.newzkl.platform.base.biz.goods.application.provider;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.facade.model.SpuRpcQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsTagEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 商品 facade 标签透传测试
 *
 * <p>域内 {@code SpuVO.tagList} 需经 {@code ApiSpuVO} 传给 market/store 等跨域消费方</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("商品 facade 标签透传")
class SpuProviderTagTest {

    @Mock
    private SpuDomain spuDomain;

    @InjectMocks
    private SpuProvider spuProvider;

    @Test
    @DisplayName("spuPage: 标签与短视频标记随 ApiSpuVO 透传")
    void spuPage_shouldCarryTagList() {
        SpuVO spu = new SpuVO();
        spu.setId(1L);
        spu.setName("goods-1");
        spu.setUploadVideoFlag(1);
        spu.setTagList(GoodsTagEnum.resolve(SpuEnum.DeliverTimeType.DAY_LESS_2, 1));
        Page<SpuVO> page = new Page<>(1, 10);
        page.setRecords(List.of(spu));
        page.setTotal(1);
        when(spuDomain.querySpuPage(any())).thenReturn(page);

        Page<ApiSpuVO> result = spuProvider.spuPage(new SpuRpcQuery());

        ApiSpuVO apiSpu = result.getRecords().get(0);
        assertEquals(2, apiSpu.getTagList().size());
        assertEquals(GoodsTagEnum.SHORT_VIDEO.getCode(), apiSpu.getTagList().get(0).getCode());
        assertEquals(GoodsTagEnum.DELIVER_WITHIN_48H.getCode(), apiSpu.getTagList().get(1).getCode());
        assertEquals("短视频", apiSpu.getTagList().get(0).getName());
    }
}
