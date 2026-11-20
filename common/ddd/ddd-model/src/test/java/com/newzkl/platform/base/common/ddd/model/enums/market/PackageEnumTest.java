package com.newzkl.platform.base.common.ddd.model.enums.market;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 通用套餐枚举契约测试
 *
 * <p>锁定套餐类型到额度单位与钱包科目的映射, 以及枚举以 code 落库与序列化</p>
 */
@DisplayName("通用套餐枚举")
class PackageEnumTest {

    @Test
    @DisplayName("套餐类型映射额度单位与钱包科目")
    void shouldMapTypeToQuotaUnitAndPurseType() {
        assertEquals("个", PackageEnum.Type.SEAT.getQuotaUnit());
        assertEquals(PurseEnum.Type.GOODS_SEAT, PackageEnum.Type.SEAT.getPurseType());

        assertEquals("算力", PackageEnum.Type.COMPUTING.getQuotaUnit());
        assertEquals(PurseEnum.Type.COMPUTING, PackageEnum.Type.COMPUTING.getPurseType());

        assertEquals("次", PackageEnum.Type.BLOCKCHAIN.getQuotaUnit());
        assertEquals(PurseEnum.Type.BLOCK_CHAIN, PackageEnum.Type.BLOCKCHAIN.getPurseType());

        assertEquals("项", PackageEnum.Type.SERVICE.getQuotaUnit());
        assertNull(PackageEnum.Type.SERVICE.getPurseType());
    }

    @Test
    @DisplayName("枚举按 code 序列化")
    void shouldSerializeByCode() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        assertEquals("1", objectMapper.writeValueAsString(PackageEnum.Type.SEAT));
        assertEquals("3", objectMapper.writeValueAsString(PackageEnum.Type.BLOCKCHAIN));
        assertEquals("4", objectMapper.writeValueAsString(PackageEnum.Type.SERVICE));
    }

    @Test
    @DisplayName("错误码号段与文案可用")
    void shouldExposePackageErrorCodes() {
        assertEquals(2500, PackageErrorCode.PACKAGE_NOT_FOUND.getCode());
        assertNotNull(PackageErrorCode.PACKAGE_QUOTA_INVALID.getMessage());
    }
}
