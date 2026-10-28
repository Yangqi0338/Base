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

    /**
     * SPU 视图转操作对象
     */
    SpuDTO vo2DTO(SpuVO spuVO);
}
