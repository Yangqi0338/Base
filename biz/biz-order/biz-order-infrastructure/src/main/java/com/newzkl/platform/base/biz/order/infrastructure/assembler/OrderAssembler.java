package com.newzkl.platform.base.biz.order.infrastructure.assembler;

import com.newzkl.platform.base.biz.order.infrastructure.entity.OrderDO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.SkuOrderDO;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.vo.OrderAmountVO;
import com.newzkl.platform.base.common.ddd.model.BaseConvert;
import org.mapstruct.*;

@Mapper(componentModel = "spring", uses = {BaseConvert.class})
public interface OrderAssembler {

    @Mappings({
            @Mapping(target = "amount", source = "entity")
    })
    SkuOrderDTO toDTO(SkuOrderDO entity);
    @Mappings({
            @Mapping(target = "amount", source = "entity")
    })
    OrderDTO toDTO(OrderDO entity);

    SkuOrderDO toDO(SkuOrderDTO dto);

    OrderDO toDO(OrderDTO dto);

    @AfterMapping
    default void fillOrderEntity(@MappingTarget OrderDO entity, OrderDTO dto) {
        if (dto != null && dto.getAmount() != null) {
            toAmount(entity, dto.getAmount());
        }
    }

    @AfterMapping
    default void fillSkuOrderEntity(@MappingTarget SkuOrderDO entity, SkuOrderDTO dto) {
        if (dto != null && dto.getAmount() != null) {
            toAmount(entity, dto.getAmount());
        }
    }

    OrderAmountVO toAmount(SkuOrderDO entity);
    void toAmount(@MappingTarget SkuOrderDO entity, OrderAmountVO amount);
    OrderAmountVO toAmount(OrderDO entity);
    void toAmount(@MappingTarget OrderDO entity, OrderAmountVO amount);

}
