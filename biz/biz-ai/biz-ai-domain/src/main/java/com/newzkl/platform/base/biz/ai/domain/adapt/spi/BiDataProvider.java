package com.newzkl.platform.base.biz.ai.domain.adapt.spi;

import com.newzkl.platform.base.biz.ai.model.bi.BiQueryRequest;
import com.newzkl.platform.base.biz.ai.model.bi.BiTableMeta;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.util.List;
import java.util.Map;

/**
 * BI 数据来源扩展点（biz-ai 定义，plugin-bi 实现的可选装配 SPI）
 *
 * <p>与 {@code domain/adapt/api} 的出站端口方向相反: 本扩展点由外部插件实现、本域调用,
 * 部署时按是否装配 plugin-bi 决定可用性, 未装配时上层短路返回不可用提示</p>
 *
 * <p>统一接口：元数据查询 + 数据查询，一个接口干一件事</p>
 * <p>所有方法的 accountId 参数 = 当前登录账号（由上层从 SecurityUtils 注入，不经 LLM 传参，租户隔离红线）</p>
 *
 * @author KC
 */
public interface BiDataProvider {

    /**
     * 获取指定身份的全部宽表字段元数据（含 aiHint/派生指标）
     *
     * @param identity 身份（为 null 表示未识别身份）
     * @return 该身份下所有可查询的宽表字段描述（给 AI 看的 schema）
     */
    List<BiTableMeta> getTableMetas(AccountEnum.Identity identity);

    /**
     * 按元数据组装查询并执行
     *
     * @param className 宽表标识（对应 BiTableMeta.className）
     * @param identity  身份
     * @param accountId 当前账号 ID（租户隔离必传）
     * @param request   查询请求（AI 组装的条件）
     * @return 查询结果（每行一个 Map，key=字段名，value=值）
     */
    List<Map<String, Object>> assembleAndQuery(String className, AccountEnum.Identity identity, Long accountId,
                                               BiQueryRequest request);
}