package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageStorageApi;
import com.newzkl.platform.base.biz.ai.infrastructure.showvideos.ShowvideosVideoClient;
import com.newzkl.platform.base.biz.ai.infrastructure.showvideos.ShowvideosVideoRes;
import com.newzkl.platform.base.biz.ai.infrastructure.showvideos.VideoQueueFullException;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoProviderResultDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoSubmitCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 视频供应商通道提交结果映射测试
 */
class AiVideoProviderApiImplUnitTest {

    private final ShowvideosVideoClient client = mock(ShowvideosVideoClient.class);
    private final AiImageStorageApi storage = mock(AiImageStorageApi.class);
    private final AiVideoProviderApiImpl api = new AiVideoProviderApiImpl(client, storage);

    @BeforeEach
    void setUp() {
        when(storage.transferToAliyunOss(anyString())).thenReturn("https://oss.example.com/first.png");
    }

    @Test
    void mapsQueueFullToRetryable() {
        when(client.submitAd(anyString(), anyMap())).thenThrow(new VideoQueueFullException("queue full"));

        AiVideoProviderResultDTO result = api.submitOnce(command());

        assertFalse(result.isAccepted());
        assertFalse(result.isRejected());
        assertTrue(result.isRetryable());
    }

    @Test
    void mapsOtherExceptionToAcceptanceUnknown() {
        when(client.submitAd(anyString(), anyMap())).thenThrow(new IllegalStateException("network"));

        AiVideoProviderResultDTO result = api.submitOnce(command());

        assertFalse(result.isAccepted());
        assertFalse(result.isRejected());
        assertFalse(result.isRetryable());
        assertEquals("SUBMIT_ACCEPTANCE_UNKNOWN", result.getErrorCode());
    }

    @Test
    void mapsAcceptedResponse() {
        ShowvideosVideoRes.SubmitResponse response = new ShowvideosVideoRes.SubmitResponse();
        response.setCode(200);
        ShowvideosVideoRes.SubmitData data = new ShowvideosVideoRes.SubmitData();
        data.setGenId(123L);
        response.setData(data);
        when(client.submitAd(anyString(), anyMap())).thenReturn(response);

        AiVideoProviderResultDTO result = api.submitOnce(command());

        assertTrue(result.isAccepted());
        assertFalse(result.isRejected());
        assertFalse(result.isRetryable());
        assertEquals(123L, result.getProviderTaskId());
    }

    private static AiVideoSubmitCommand command() {
        AiVideoSubmitCommand command = new AiVideoSubmitCommand();
        command.setImageUrl("https://cdn.example.com/first.png");
        command.setResolution("720");
        return command;
    }
}
