package com.newzkl.platform.base.biz.store.action.controller;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertTrue;

class StoreGoodsControllerRouteTest {

    @Test
    void originalDistributionDetailRouteRemainsAvailable() {
        assertTrue(Arrays.stream(StoreGoodsController.class.getDeclaredMethods())
                .anyMatch(method -> method.getName().equals("getDistributionGoodsDetail")));
    }
}
