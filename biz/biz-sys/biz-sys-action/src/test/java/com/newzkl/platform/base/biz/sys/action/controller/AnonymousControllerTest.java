package com.newzkl.platform.base.biz.sys.action.controller;

import com.newzkl.platform.base.biz.sys.domain.service.DictDomain;
import com.newzkl.platform.base.biz.sys.model.dict.res.DictRes;
import com.newzkl.platform.base.common.ddd.facade.SupplierLoginInfoVO;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

/**
 * 匿名接口控制器测试
 *
 * <p>匿名获取接口只读不写, 覆盖未配置/正常还原/脏数据兜底三类场景</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("匿名接口")
class AnonymousControllerTest {

    private static final long SUPPLIER_LOGIN_INFO_CODE = DictEnum.Key.SUPPLIER_LOGIN_INFO.getCode();

    @Mock
    private DictDomain dictDomain;

    @InjectMocks
    private AnonymousController anonymousController;

    @Test
    @DisplayName("supplierLoginInfoGet: 字典未配置返回全空对象")
    void supplierLoginInfoGetWithoutDictShouldReturnEmptyConfig() {
        when(dictDomain.dictVOByCode(SUPPLIER_LOGIN_INFO_CODE)).thenReturn(null);

        SupplierLoginInfoVO config = anonymousController.supplierLoginInfoGet().getData();

        assertNotNull(config);
        assertNull(config.getSystemTitle());
        assertNull(config.getWorkspaceName());
        assertNull(config.getWorkspaceSubName());
        assertNull(config.getLogo());
    }

    @Test
    @DisplayName("supplierLoginInfoGet: 字典 JSON 还原各字段")
    void supplierLoginInfoGetShouldParseFields() {
        DictRes dictRes = new DictRes();
        dictRes.setValue("{\"systemTitle\":\"欢迎使用数字中台系统\",\"workspaceName\":\"数字中台AI工作台\","
                + "\"workspaceSubName\":\"长策综合监理·校验全控\",\"logo\":\"https://x/logo.png\"}");
        when(dictDomain.dictVOByCode(SUPPLIER_LOGIN_INFO_CODE)).thenReturn(dictRes);

        SupplierLoginInfoVO config = anonymousController.supplierLoginInfoGet().getData();

        assertEquals("欢迎使用数字中台系统", config.getSystemTitle());
        assertEquals("数字中台AI工作台", config.getWorkspaceName());
        assertEquals("长策综合监理·校验全控", config.getWorkspaceSubName());
        assertEquals("https://x/logo.png", config.getLogo());
    }

    @Test
    @DisplayName("supplierLoginInfoGet: 字典值非法 JSON 兜底空对象, 不抛异常")
    void supplierLoginInfoGetWithBrokenJsonShouldReturnEmptyConfig() {
        DictRes dictRes = new DictRes();
        dictRes.setValue("not-a-json");
        when(dictDomain.dictVOByCode(SUPPLIER_LOGIN_INFO_CODE)).thenReturn(dictRes);

        SupplierLoginInfoVO config = anonymousController.supplierLoginInfoGet().getData();

        assertNotNull(config);
        assertNull(config.getLogo());
    }
}
