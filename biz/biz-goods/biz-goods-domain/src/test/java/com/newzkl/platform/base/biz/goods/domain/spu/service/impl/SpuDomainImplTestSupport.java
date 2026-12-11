package com.newzkl.platform.base.biz.goods.domain.spu.service.impl;

import com.newzkl.platform.base.biz.goods.model.assembler.SpuAssembler;
import com.newzkl.platform.base.biz.goods.model.assembler.SpuAssemblerImpl;
import com.newzkl.platform.base.common.ddd.model.BaseConvert;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * {@code SpuDomainImpl} 测试夹具
 */
final class SpuDomainImplTestSupport {

    private SpuDomainImplTestSupport() {
    }

    static SpuAssembler spuAssembler() {
        SpuAssemblerImpl assembler = new SpuAssemblerImpl();
        ReflectionTestUtils.setField(assembler, "baseConvert", new BaseConvert());
        return assembler;
    }
}
