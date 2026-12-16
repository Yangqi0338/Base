package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SkuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuAuditRes;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;

import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code SpuRepositoryImpl#spuAuditStateEdit} 审核态条件更新测试
 *
 * <p>用户裁决 (94) 项 4: 审核通过须清空 {@code last_refuse_reason}。普通实体更新会跳过 null 字段,
 * 必须在条件更新 wrapper 上显式 {@code set(last_refuse_reason, null)}; 本测试锁定该 SQL 片段。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SPU 审核态条件更新")
class SpuRepositoryAuditEditTest {

    @Test
    void platformAuditFlagFiltersAndSurvivesBothListProjections() throws Exception {
        ObjectMapper json = new ObjectMapper();
        SpuDAO dao = Mockito.mock(SpuDAO.class, Mockito.CALLS_REAL_METHODS);
        for (CommonEnum.YesOrNo flag : CommonEnum.YesOrNo.values()) {
            SpuQuery query = json.readValue("{\"platformAuditFlag\":" + flag.getCode() + "}", SpuQuery.class);
            var wrapper = dao.getLw(query);
            assertTrue(wrapper.getSqlSegment().contains("platform_audit_flag ="));
            assertTrue(wrapper.getParamNameValuePairs().containsValue(flag));
            assertEquals(flag == CommonEnum.YesOrNo.NO, wrapper.getSqlSegment().contains("OR platform_audit_flag IS NULL"));
            SpuDTO dto = new SpuDTO();
            dto.setPlatformAuditFlag(flag);
            for (Class<?> type : List.of(SpuVO.class, SpuAuditRes.class)) {
                var response = json.valueToTree(TransferUtils.transfer(dto, type));
                assertEquals(flag.getCode(), response.path("platformAuditFlag").asInt(-1));
            }
        }
        assertFalse(dao.getLw(new SpuQuery()).getSqlSegment().contains("platform_audit_flag"));
    }

    private static final Long SPU_ID = 30001L;

    @Mock
    private SpuDAO spuDAO;

    @Mock
    private SkuDAO skuDAO;

    @InjectMocks
    private SpuRepositoryImpl spuRepository;

    /**
     * Lambda 条件需要 MP 的 TableInfo 缓存, 纯单测下手工初始化一次 (不连库)
     */
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        // Money 列在纯单测下没有生产侧自动注册, 显式挂 TypeHandler 后才能构建 TableInfo
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(SpuExpandVO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(List.class, JacksonTypeHandler.class);
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, SpuDO.class);
    }

    /**
     * clear=true: 更新 SQL 必须显式 SET last_refuse_reason = NULL
     */
    @Test
    @DisplayName("审核通过: 显式清空 last_refuse_reason")
    void spuAuditStateEdit_shouldClearLastRefuseReason() {
        SpuDTO update = auditUpdate();
        when(spuDAO.update(any(), any())).thenReturn(1);

        spuRepository.spuAuditStateEdit(update, List.of(AuditEnum.State.AUDITING), true);

        LambdaUpdateWrapper<SpuDO> wrapper = captureUpdateWrapper();
        String sqlSet = wrapper.getSqlSet().toLowerCase();
        assertTrue(sqlSet.contains("last_refuse_reason"), "更新列应包含 last_refuse_reason, 实际: " + sqlSet);
        // null 以参数绑定呈现 (last_refuse_reason=#{...}, 绑定值为 null) → 落库即 SET ... = NULL
        assertTrue(sqlSet.contains("#{"), "显式置空应以参数绑定呈现, 实际: " + sqlSet);
        assertTrue(wrapper.getParamNameValuePairs().containsValue(null),
                "绑定值应为 null, 实际: " + wrapper.getParamNameValuePairs());
        // 条件: 仅待审核可流转
        String where = wrapper.getCustomSqlSegment().toLowerCase();
        assertTrue(where.contains("audit_state"), "WHERE 应含审核态条件, 实际: " + where);
    }

    /**
     * clear=false: 不得清空拒绝原因 (拒绝/提交/终止路径)
     */
    @Test
    @DisplayName("非通过路径: 不清空 last_refuse_reason")
    void spuAuditStateEdit_shouldKeepLastRefuseReason() {
        SpuDTO update = auditUpdate();
        update.setAuditState(AuditEnum.State.FAIL);
        when(spuDAO.update(any(), any())).thenReturn(1);

        spuRepository.spuAuditStateEdit(update, List.of(AuditEnum.State.AUDITING), false);

        String sqlSet = captureUpdateWrapper().getSqlSet();
        // 未显式 set 时 sqlSet 为 null (实体字段由 update(entity, wrapper) 在 SQL 构建期拼)
        assertTrue(sqlSet == null || !sqlSet.toLowerCase().contains("last_refuse_reason"),
                "不应清空拒绝原因, 实际: " + sqlSet);
    }

    /**
     * 构造审核态更新入参
     *
     * @return 待更新 DTO
     */
    private SpuDTO auditUpdate() {
        SpuDTO update = new SpuDTO();
        update.setId(SPU_ID);
        update.setAuditState(AuditEnum.State.SUCCESS);
        return update;
    }

    /**
     * 捕获条件更新 wrapper
     *
     * @return 更新条件包装器
     */
    @SuppressWarnings("unchecked")
    private LambdaUpdateWrapper<SpuDO> captureUpdateWrapper() {
        ArgumentCaptor<LambdaUpdateWrapper<SpuDO>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(spuDAO).update(any(), captor.capture());
        return captor.getValue();
    }
}
