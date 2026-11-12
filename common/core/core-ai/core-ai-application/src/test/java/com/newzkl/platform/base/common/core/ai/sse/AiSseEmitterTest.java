package com.newzkl.platform.base.common.core.ai.sse;

import cn.hutool.json.JSONUtil;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiSseEmitterTest {

    @Test
    void sendImageSerializesExpectedJson() throws Exception {
        CapturingEmitter emitter = new CapturingEmitter();

        emitter.sendImage("https://cdn.example.com/a.png", 1024, 768, "一只猫");

        String json = emitter.events.get(0);
        assertTrue(json.contains("\"type\":\"image\""));
        assertTrue(json.contains("\"url\":\"https://cdn.example.com/a.png\""));
        assertTrue(json.contains("\"width\":1024"));
        assertTrue(json.contains("\"height\":768"));
        assertTrue(json.contains("\"alt\":\"一只猫\""));
    }

    @Test
    void heartbeatKeepsSendingUntilDone() throws Exception {
        CapturingEmitter emitter = new CapturingEmitter();

        emitter.startHeartbeat(20);
        Thread.sleep(90);
        int beforeDone = emitter.heartbeats.get();
        assertTrue(beforeDone >= 1);

        emitter.sendDone();
        Thread.sleep(60);
        assertEquals(beforeDone, emitter.heartbeats.get());
    }

    /**
     * 捕获事件与心跳的测试发射器
     */
    private static class CapturingEmitter extends AiSseEmitter {

        private final List<String> events = new ArrayList<>();

        private final AtomicInteger heartbeats = new AtomicInteger();

        @Override
        protected void sendEvent(Object event) {
            events.add(JSONUtil.toJsonStr(event));
        }

        @Override
        protected void sendHeartbeat() {
            heartbeats.incrementAndGet();
        }
    }
}
