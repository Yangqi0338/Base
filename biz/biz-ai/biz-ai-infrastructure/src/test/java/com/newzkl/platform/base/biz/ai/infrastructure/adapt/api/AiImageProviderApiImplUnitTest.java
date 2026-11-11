package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.infrastructure.productimg.ProductimgImageClient;
import com.newzkl.platform.base.biz.ai.infrastructure.productimg.ProductimgImageRes;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 生图供应商通道失败原因提取测试
 */
class AiImageProviderApiImplUnitTest {

    private static final long GEN_ID = 144472299L;

    private final ProductimgImageClient client = mock(ProductimgImageClient.class);

    private final AiImageProviderApiImpl api = new AiImageProviderApiImpl(client, null);

    @Test
    void shouldTakeErrorFromTopMessageWhenDataHasNoFailureDetail() {
        ProductimgImageRes.QueryResponse response = new ProductimgImageRes.QueryResponse();
        response.setGenStatus("failed");
        response.setData(new ProductimgImageRes.QueryData());
        response.setMessage("{\"status\":\"error\",\"type\":\"workflow_start_node_required\","
                + "\"error\":\"开始节点, 字段：strategy 被要求不能为空，或去掉开始节点中对应字段的必填选项\"}");
        when(client.query(GEN_ID)).thenReturn(response);

        AiImageDrawResult result = api.query(AiEnum.ModelSceneCode.SCENE, GEN_ID);

        assertEquals(AiEnum.ImageDrawStatus.FAILED, result.getStatus());
        assertEquals("开始节点, 字段：strategy 被要求不能为空，或去掉开始节点中对应字段的必填选项", result.getErrorMsg());
    }
}
