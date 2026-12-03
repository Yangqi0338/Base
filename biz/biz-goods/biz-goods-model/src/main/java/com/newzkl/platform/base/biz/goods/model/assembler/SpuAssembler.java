package com.newzkl.platform.base.biz.goods.model.assembler;

import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.model.BaseAssembler;
import com.newzkl.platform.base.common.ddd.model.BaseConvert;
import org.mapstruct.*;
import org.mapstruct.MappingConstants.ComponentModel;

/**
 * spu 装配器
 *
 * @author KC
 */
@Mapper(componentModel = ComponentModel.SPRING, uses = {BaseConvert.class})
public interface SpuAssembler extends BaseAssembler<SpuDTO, SpuVO> {

    @Override
    @Mapping(target = "scrollImg", expression = "java(dto.getScrollImg() != null ? String.join(\",\", dto.getScrollImg()) : null)")
    @Mapping(target = "video", expression = "java(dto.getVideo() != null ? String.join(\",\", dto.getVideo()) : null)")
    @Mapping(target = "detail", expression = "java(dto.getDetail() != null ? String.join(\",\", dto.getDetail()) : null)")
    SpuVO req2VO(SpuDTO dto);

    /**
     * SPU 视图转操作对象
     */
    @Mapping(target = "scrollImg", expression = "java(spuVO.getScrollImg() != null ? java.util.Arrays.asList(spuVO.getScrollImg().split(\",\")) : java.util.List.of())")
    @Mapping(target = "video", expression = "java(spuVO.getVideo() != null ? java.util.Arrays.asList(spuVO.getVideo().split(\",\")) : java.util.List.of())")
    @Mapping(target = "detail", expression = "java(spuVO.getDetail() != null ? java.util.Arrays.asList(spuVO.getDetail().split(\",\")) : java.util.List.of())")
    SpuDTO vo2DTO(SpuVO spuVO);
}
