package com.newzkl.platform.base.biz.goods.model.assembler;

import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuAttributeDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.model.BaseAssembler;
import com.newzkl.platform.base.common.ddd.model.BaseConvert;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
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
    @Mappings({
            @Mapping(target = "skuList", ignore = true),
            @Mapping(target = "spuSaleAttributeList", ignore = true),
            @Mapping(target = "spuParamAttributeList", ignore = true),
    })
    SpuDTO vo2DTO(SpuVO spuVO);

    /**
     * SPU 属性视图转操作对象
     */
    SpuAttributeDTO attributeVO2DTO(SpuAttributeVO attributeVO);
}
