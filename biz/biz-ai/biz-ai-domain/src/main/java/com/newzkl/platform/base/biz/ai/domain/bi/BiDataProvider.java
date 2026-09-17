package com.newzkl.platform.base.biz.ai.domain.bi;

import com.newzkl.platform.base.biz.ai.domain.bi.meta.BiQueryRequest;
import com.newzkl.platform.base.biz.ai.domain.bi.meta.BiTableMeta;

import java.util.List;
import java.util.Map;

/**
 * BI 数据来源 SPI（biz-ai 定义，plugin-bi 实现）
 *
 * <p>统一接口：元数据查询 + 数据查询，一个接口干一件事。</p>
 * <p>所有方法的 accountId 参数 = 当前登录账号（由 Controller 从 SecurityUtils 注入，不经 LLM 传参，租户隔离红线）。</p>
 *
 * @author KC
 */
public interface BiDataProvider {

    /**
     * 获取指定身份的全部宽表字段元数据（含 aiHint/派生指标）
     *
     * @param identity 身份标识（SUPPLIER/CHANNEL/ADMIN 等）
     * @return 该身份下所有可查询的宽表字段描述（给 AI 看的 schema）
     */
    List<BiTableMeta> getTableMetas(String identity);

    /**
     * 按元数据组装查询并执行
     *
     * @param className 宽表 DO 的全限定类名（对应 BiTableMeta.className）
     * @param identity  身份标识
     * @param accountId 当前账号 ID（租户隔离必传）
     * @param request   查询请求（AI 组装的条件）
     * @return 查询结果（每行一个 Map，key=字段名，value=值）
     */
    List<Map<String, Object>> assembleAndQuery(String className, String identity, Long accountId, BiQueryRequest request);
}
