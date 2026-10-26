package com.newzkl.platform.base.common.ddd.action.config;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.thoughtworks.qdox.model.JavaClass;
import com.thoughtworks.qdox.model.JavaField;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 全局异常处理器 QDox 字段业务名提取测试
 *
 * <p>验证开发期磁盘读源码路径: 取本测试类字段 javadoc 首行, 拼默认校验文案。</p>
 *
 * @author KC
 */
class GlobalExceptionHandlerTest {

    /**
     * 平台异常: 保留错误码, 对外固定文案, 内部明细不外泄
     */
    @Test
    void platformExceptionReturnsFixedMessage() {
        PlatformResult<?> result = new GlobalExceptionHandler()
                .handlePlatformException(new PlatformException(1234, "内部明细"));

        assertEquals(1234, result.getCode());
        assertEquals("网络繁忙，请重试或联系客服", result.getMessage());
    }

    /**
     * 业务异常: 错误码与文案原样对外
     */
    @Test
    void businessExceptionKeepsMessage() {
        PlatformResult<?> result = new GlobalExceptionHandler()
                .handleBusinessException(new BusinessException(2004, "未找到订单"));

        assertEquals(2004, result.getCode());
        assertEquals("未找到订单", result.getMessage());
    }

    /**
     * 兜底异常: 固定未知错误文案, 不泄露原始异常信息
     */
    @Test
    void unknownExceptionReturnsFixedMessage() {
        PlatformResult<?> result = new GlobalExceptionHandler()
                .handleException(new IllegalStateException("db down"), null);

        assertEquals(BaseErrorCode.SERVER.getCode(), result.getCode());
        assertEquals("未知错误，请重试或联系客服", result.getMessage());
    }

    /**
     * 首行截断: 多行注释仅取首个业务语义片段
     */
    @Test
    void firstLineTruncatesAtStop() throws Exception {
        String head = invokeFirstLine("所属课程ID, 关联课程表主键");
        assertEquals("所属课程ID", head);
    }

    /**
     * 空注释返回空串
     */
    @Test
    void firstLineBlankReturnsEmpty() throws Exception {
        assertEquals("", invokeFirstLine("  "));
    }

    /**
     * QDox 磁盘读: 取主源码类 {@code BaseReq.id} 的 javadoc(验证跨模块 src/main/java 扫描)
     */
    @Test
    void qdoxReadsFieldCommentFromDisk() throws Exception {
        JavaClass javaClass = CommonUtil.findJavaClass(com.newzkl.platform.base.common.ddd.model.req.BaseReq.class);
        JavaField field = CommonUtil.findJavaField(javaClass, "id");
        assertEquals("id", field.getComment().trim());
    }

    /**
     * 反射调用私有 firstLine
     *
     * @param comment 注释体
     * @return 首行
     */
    private String invokeFirstLine(String comment) throws Exception {
        Method m = GlobalExceptionHandler.class.getDeclaredMethod("firstLine", String.class);
        m.setAccessible(true);
        return (String) m.invoke(new GlobalExceptionHandler(), comment);
    }
}
