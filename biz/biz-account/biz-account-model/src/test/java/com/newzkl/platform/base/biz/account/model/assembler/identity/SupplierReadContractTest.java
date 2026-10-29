package com.newzkl.platform.base.biz.account.model.assembler.identity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.newzkl.platform.base.biz.account.model.dto.SupplierDTO;
import com.newzkl.platform.base.biz.account.model.res.SupplierAuditRes;
import com.newzkl.platform.base.biz.account.model.res.SupplierRes;
import com.newzkl.platform.base.biz.account.model.vo.CompanyInfoVO;
import com.newzkl.platform.base.biz.account.model.vo.SupplierAccountVO;
import com.newzkl.platform.base.biz.account.model.vo.SupplierExt;
import com.newzkl.platform.base.biz.account.model.vo.SupplierVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.money.MoneyJsonSerializer;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 供应商读链路出参契约测试
 *
 * <p>纯 JUnit 5 + Jackson, 不启动 Spring 容器、不连数据库, 只锁 assembler 映射与 JSON 出参形态。
 * 覆盖三个读端点共用的装配路径:</p>
 * <ul>
 *   <li>{@code GET /user/supplier/supplier} → {@link SupplierRes} ({@code vo2Res})</li>
 *   <li>{@code GET /user/supplier/base} → {@link SupplierDTO} ({@code vo2DTO})</li>
 *   <li>{@code POST /audit/supplier/page} → {@link SupplierAuditRes} ({@code accountVO2AuditRes})</li>
 *   <li>{@code GET /audit/supplier/detail} → {@link SupplierAuditRes} ({@code vo2AuditRes})</li>
 * </ul>
 *
 * <p>JSON 断言同时是前端契约的判据: 枚举按 {@code @JsonValue} 的 code 下发数字, {@link Money}
 * 按全局序列化器下发元字符串, {@code companyInfo} 下发嵌套对象而非 JSON 串。</p>
 *
 * @author KC
 */
@DisplayName("供应商读链路出参契约")
class SupplierReadContractTest {

    /**
     * 被测装配器, MapStruct 生成的实现类不依赖 Spring 容器
     */
    private final SupplierAssembler assembler = new SupplierAssemblerImpl();

    @Test
    @DisplayName("详情 SupplierRes: 主数据字段全量搬运, companyAreaCode 不丢")
    void vo2Res_shouldCarrySupplierColumns() {
        CompanyInfoVO companyInfo = new CompanyInfoVO();
        companyInfo.setCompanyName("杭州某某科技有限公司");
        companyInfo.setCompanyBody("大陆企业");

        SupplierVO vo = new SupplierVO();
        vo.setId(1001L);
        vo.setName("杭州某某科技有限公司");
        vo.setState(SupplierEnum.State.NORMAL);
        vo.setAuditState(AuditEnum.State.SUCCESS);
        vo.setAuditRefuseReason("营业执照模糊");
        vo.setCompanyAreaCode("330100");
        vo.setCompanyInfo(companyInfo);
        vo.setIndustryIdList("11,12");
        vo.setPromisePayState(CommonEnum.YesOrNo.YES);
        vo.setPromisePayAuditState(AuditEnum.State.SUCCESS);
        vo.setPromisePayConfig(SupplierEnum.PromisePayConfig.DELAY);
        vo.setPeriodSetState(CommonEnum.YesOrNo.YES);
        vo.setPromisePayAmount(Money.of("1000"));
        vo.setShouldPromisePayAmount(Money.of("5000"));
        vo.setInTime(LocalDateTime.of(2026, 10, 1, 10, 0));
        SettlementConfigVO periodSetConfig = new SettlementConfigVO();
        periodSetConfig.setOrderType(EarningsEnum.SettleType.RECEIVE);
        vo.setPeriodSetConfig(periodSetConfig);

        SupplierRes res = assembler.vo2Res(vo);

        assertEquals(1001L, res.getId());
        // 修复点: SupplierVO 曾缺该字段, 详情出参企业区域恒为 null
        assertEquals("330100", res.getCompanyAreaCode());
        assertEquals("杭州某某科技有限公司", res.getName());
        assertEquals(SupplierEnum.State.NORMAL, res.getState());
        assertEquals(AuditEnum.State.SUCCESS, res.getAuditState());
        assertEquals("营业执照模糊", res.getAuditRefuseReason());
        assertSame(companyInfo, res.getCompanyInfo());
        assertEquals("11,12", res.getIndustryIdList());
        assertEquals(CommonEnum.YesOrNo.YES, res.getPromisePayState());
        assertEquals(AuditEnum.State.SUCCESS, res.getPromisePayAuditState());
        assertEquals(SupplierEnum.PromisePayConfig.DELAY, res.getPromisePayConfig());
        assertEquals(CommonEnum.YesOrNo.YES, res.getPeriodSetState());
        assertEquals(0, res.getPromisePayAmount().getAmount().compareTo(new BigDecimal("1000")));
        assertEquals(0, res.getShouldPromisePayAmount().getAmount().compareTo(new BigDecimal("5000")));
        assertEquals(LocalDateTime.of(2026, 10, 1, 10, 0), res.getInTime());
        assertSame(periodSetConfig, res.getPeriodSetConfig());
    }

    @Test
    @DisplayName("纯净详情 SupplierDTO: companyAreaCode / inTime 随写读回")
    void vo2DTO_shouldCarrySupplierColumns() {
        SupplierVO vo = new SupplierVO();
        vo.setId(1001L);
        vo.setName("杭州某某科技有限公司");
        vo.setState(SupplierEnum.State.NORMAL);
        vo.setAuditState(AuditEnum.State.SUCCESS);
        vo.setCompanyAreaCode("330100");
        vo.setInTime(LocalDateTime.of(2026, 10, 1, 10, 0));

        SupplierDTO dto = assembler.vo2DTO(vo);

        assertEquals("330100", dto.getCompanyAreaCode());
        assertEquals(LocalDateTime.of(2026, 10, 1, 10, 0), dto.getInTime());
        assertEquals(SupplierEnum.State.NORMAL, dto.getState());
    }

    @Test
    @DisplayName("审核分页 SupplierAuditRes: 真实姓名与账号名来自联表 account 列")
    void accountVO2AuditRes_shouldMapAccountColumns() {
        CompanyInfoVO companyInfo = new CompanyInfoVO();
        companyInfo.setCompanyName("杭州某某科技有限公司");

        SupplierExt ext = new SupplierExt();
        ext.setApplyTime(LocalDateTime.of(2026, 10, 29, 10, 30));

        SupplierAccountVO vo = new SupplierAccountVO();
        vo.setId(1001L);
        vo.setUsername("13800000000");
        vo.setRealName("张三");
        vo.setState(SupplierEnum.State.AUDITING);
        vo.setAuditState(AuditEnum.State.AUDITING);
        vo.setCompanyInfo(companyInfo);
        vo.setIndustryIdList("11,12");
        vo.setExt(ext);

        SupplierAuditRes res = assembler.accountVO2AuditRes(vo);

        assertEquals(1001L, res.getId());
        assertEquals("13800000000", res.getUsername());
        // 修复点: 联表已取 a.real_name, 出参曾无字段承接, 平台审核列表「真实姓名」列恒空
        assertEquals("张三", res.getRealName());
        assertEquals(SupplierEnum.State.AUDITING, res.getState());
        assertEquals(AuditEnum.State.AUDITING, res.getAuditState());
        assertSame(companyInfo, res.getCompanyInfo());
        assertEquals("11,12", res.getIndustryIdList());
        assertSame(ext, res.getExt());
    }

    @Test
    @DisplayName("审核详情 SupplierAuditRes: 主数据字段搬运, 账号副数据待 domain 补齐")
    void vo2AuditRes_shouldCarrySupplierColumns() {
        CompanyInfoVO companyInfo = new CompanyInfoVO();
        companyInfo.setCompanyName("杭州某某科技有限公司");
        companyInfo.setCompanyBody("大陆企业");

        SupplierExt ext = new SupplierExt();
        ext.setApplyTime(LocalDateTime.of(2026, 10, 29, 10, 30));

        SupplierVO vo = new SupplierVO();
        vo.setId(1001L);
        vo.setState(SupplierEnum.State.INIT);
        vo.setAuditState(AuditEnum.State.FAIL);
        vo.setAuditRefuseReason("营业执照模糊");
        vo.setCompanyInfo(companyInfo);
        vo.setIndustryIdList("11,12");
        vo.setPromisePayAuditState(AuditEnum.State.FAIL);
        vo.setPeriodSetState(CommonEnum.YesOrNo.NO);
        vo.setExt(ext);

        SupplierAuditRes res = assembler.vo2AuditRes(vo);

        assertEquals(1001L, res.getId());
        assertEquals(SupplierEnum.State.INIT, res.getState());
        assertEquals(AuditEnum.State.FAIL, res.getAuditState());
        assertEquals("营业执照模糊", res.getAuditRefuseReason());
        assertSame(companyInfo, res.getCompanyInfo());
        assertEquals("11,12", res.getIndustryIdList());
        assertEquals(AuditEnum.State.FAIL, res.getPromisePayAuditState());
        assertEquals(CommonEnum.YesOrNo.NO, res.getPeriodSetState());
        assertSame(ext, res.getExt());
    }

    @Test
    @DisplayName("JSON 出参: 枚举下发数字 code, 金额下发元字符串, companyInfo 下发嵌套对象")
    void jsonContract_shouldBeCodeStringAndNestedObject() throws Exception {
        CompanyInfoVO companyInfo = new CompanyInfoVO();
        companyInfo.setCompanyName("杭州某某科技有限公司");
        companyInfo.setCompanyBody("大陆企业");
        companyInfo.setCompanyAreaCode("330106");
        companyInfo.setManageIndustryIdList("11,12");

        SupplierAuditRes res = new SupplierAuditRes();
        res.setId(1001L);
        res.setState(SupplierEnum.State.NORMAL);
        res.setAuditState(AuditEnum.State.AUDITING);
        res.setPromisePayState(CommonEnum.YesOrNo.YES);
        res.setPromisePayAmount(Money.of("5000"));
        res.setCompanyInfo(companyInfo);

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new SimpleModule().addSerializer(Money.class, new MoneyJsonSerializer()));
        JsonNode node = mapper.readTree(mapper.writeValueAsString(res));

        // 枚举走 @JsonValue 的 code, 不是 name 也不是 ordinal 以外的字符串
        assertTrue(node.get("state").isNumber(), "state 应下发数字 code");
        assertEquals(2, node.get("state").asInt());
        assertTrue(node.get("auditState").isNumber(), "auditState 应下发数字 code");
        assertEquals(1, node.get("auditState").asInt());
        assertEquals(1, node.get("promisePayState").asInt());
        // Money 全局序列化为元字符串, 不是 {cent,currency} 对象
        assertEquals("5000.00", node.get("promisePayAmount").asText());
        // companyInfo 已由 JacksonTypeHandler 反序列化为对象, 出参保持嵌套对象而非 JSON 串
        assertTrue(node.get("companyInfo").isObject());
        assertEquals("杭州某某科技有限公司", node.get("companyInfo").get("companyName").asText());
        assertEquals("大陆企业", node.get("companyInfo").get("companyBody").asText());
        // 企业区域编码随 companyInfo JSON 透传, 写侧据此落 supplier.company_area_code
        assertEquals("330106", node.get("companyInfo").get("companyAreaCode").asText());
        assertNotNull(node.get("companyInfo").get("manageIndustryIdList"));
    }

    @Test
    @DisplayName("审核出参 JSON: ext 内申请时间平展为顶层 applyTime")
    void jsonContract_shouldUnwrapApplyTimeFromExt() throws Exception {
        SupplierExt ext = new SupplierExt();
        ext.setApplyTime(LocalDateTime.of(2026, 10, 29, 10, 30));

        SupplierAuditRes res = new SupplierAuditRes();
        res.setId(1001L);
        res.setExt(ext);

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        JsonNode node = mapper.readTree(mapper.writeValueAsString(res));

        // 出参契约是扁平键, 前端直接读 applyTime, 不读 ext.applyTime
        assertFalse(node.has("ext"));
        assertNotNull(node.get("applyTime"));
        assertFalse(node.get("applyTime").isNull());
    }
}
