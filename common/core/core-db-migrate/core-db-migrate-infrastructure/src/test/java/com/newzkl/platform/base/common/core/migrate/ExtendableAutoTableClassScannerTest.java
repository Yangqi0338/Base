package com.newzkl.platform.base.common.core.migrate;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 插件 DO 继承覆盖扫描规则测试
 */
class ExtendableAutoTableClassScannerTest {

    static class SupplierDO {
    }

    static class PlatformSupplierDO extends SupplierDO {
    }

    static class SpuDO {
    }

    static class AnotherSupplierDO {
    }

    /** 测试用表名映射, 与 AutoTable 去掉 DO 后缀的规则无关 */
    private static final Function<Class<?>, String> TABLE_NAME = Map.<Class<?>, String>of(
            SupplierDO.class, "supplier",
            PlatformSupplierDO.class, "supplier",
            SpuDO.class, "spu",
            AnotherSupplierDO.class, "supplier")::get;

    @Test
    void subclassOnSameTableReplacesParent() {
        Set<Class<?>> result = ExtendableAutoTableClassScanner.retainLeaves(
                Set.of(SupplierDO.class, PlatformSupplierDO.class, SpuDO.class), TABLE_NAME);

        assertEquals(Set.of(PlatformSupplierDO.class, SpuDO.class), result);
    }

    @Test
    void parentKeptWhenPluginNotAssembled() {
        Set<Class<?>> result = ExtendableAutoTableClassScanner.retainLeaves(
                Set.of(SupplierDO.class, SpuDO.class), TABLE_NAME);

        assertEquals(Set.of(SupplierDO.class, SpuDO.class), result);
    }

    @Test
    void unrelatedClassesOnSameTableLeftForAutoTableToReject() {
        Set<Class<?>> result = ExtendableAutoTableClassScanner.retainLeaves(
                Set.of(SupplierDO.class, AnotherSupplierDO.class), TABLE_NAME);

        assertEquals(Set.of(SupplierDO.class, AnotherSupplierDO.class), result);
    }
}
