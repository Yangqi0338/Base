package com.newzkl.platform.base.biz.market.action.controller;

import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageCreateReq;
import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageUpdateReq;
import com.newzkl.platform.base.biz.market.model.vo.market.VirtualPackageRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 通用套餐接口契约测试
 *
 * <p>断言服务套餐的等级入参与出参字段, 以及平台配置路径
 *
 * @author KC
 */
@DisplayName("通用套餐接口契约")
class VirtualPackageContractTest {

    @Test
    @DisplayName("服务套餐创建与修改入参包含 levelId")
    void shouldExposeLevelIdOnWriteRequest() throws NoSuchFieldException {
        Field createLevelId = VirtualPackageCreateReq.class.getDeclaredField("levelId");
        assertEquals(Long.class, createLevelId.getType());
        Field updateLevelId = VirtualPackageUpdateReq.class.getDeclaredField("levelId");
        assertEquals(Long.class, updateLevelId.getType());
    }

    @Test
    @DisplayName("套餐出参包含等级名称与等级值")
    void shouldExposeLevelInfoOnResponse() throws NoSuchFieldException {
        assertEquals(String.class, VirtualPackageRes.class.getDeclaredField("levelName").getType());
        assertEquals(Integer.class, VirtualPackageRes.class.getDeclaredField("levelValue").getType());
    }

    @Test
    @DisplayName("平台配置与可售查询路径保持不变")
    void shouldKeepMarketPaths() throws NoSuchMethodException {
        RequestMapping mapping = VirtualPackageController.class.getAnnotation(RequestMapping.class);
        assertNotNull(mapping);
        assertArrayEquals(new String[]{"/market/virtualPackage"}, mapping.value());
        PostMapping create = VirtualPackageController.class
                .getMethod("create", VirtualPackageCreateReq.class)
                .getAnnotation(PostMapping.class);
        assertArrayEquals(new String[]{"/create"}, create.value());
    }
}
