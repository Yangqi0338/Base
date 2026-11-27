package com.newzkl.platform.base.biz.content.action.controller;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VideoControllerRouteTest {

    @Test
    void recommendRouteIsMovedOutOfBaseController() {
        assertFalse(Arrays.stream(VideoController.class.getDeclaredMethods())
                .anyMatch(method -> method.getName().equals("getRecommendList")));
        assertTrue(Arrays.stream(VideoController.class.getDeclaredMethods())
                .anyMatch(method -> method.getName().equals("getVideoPage")));
    }
}
