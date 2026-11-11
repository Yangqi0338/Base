package com.newzkl.platform.base.biz.goods.domain.spu;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuAuditRes;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.money.MoneyJsonSerializer;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SPU 读链路出参契约测试
 *
 * <p>纯 JUnit 5 + Jackson, 不启动 Spring、不连库, 只锁装配与 JSON 形态。覆盖:</p>
 * <ul>
 *   <li>{@code POST /goods/spu/spuPage} / {@code GET /goods/spu/spu} → {@link SpuVO}</li>
 *   <li>{@code POST /audit/spu/page} → {@link SpuAuditRes}</li>
 * </ul>
 *
 * <p>关键回归点: {@code SpuAuditRes.state} 曾用 {@code Integer} 承接枚举, Hutool 默认拷贝按
 * {@code ordinal()} 落值, 「在售(code=2,ordinal=3)」会错成 3; 前端 {@code SPU_STATE} 按 code 判定,
 * 列表状态列因此错位。改为枚举同类型直拷后由 {@code @JsonValue} 输出 code。</p>
 *
 * @author KC
 */
@DisplayName("SPU 读链路出参契约")
class SpuReadContractTest {

    /**
     * 与 JacksonConfig 装配口径一致的最小 ObjectMapper (Money 元字符串)
     */
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new SimpleModule().addSerializer(Money.class, new MoneyJsonSerializer()));

    @Test
    @DisplayName("审核列表 SpuAuditRes: state/auditState 保留枚举 code, 不再走 ordinal")
    void transfer_shouldKeepEnumCodeNotOrdinal() throws Exception {
        SpuDTO dto = new SpuDTO();
        dto.setId(1001L);
        dto.setName("测试商品");
        dto.setState(SpuEnum.State.SALE);
        dto.setAuditState(AuditEnum.State.SUCCESS);
        dto.setSupplyPrice(Money.of("10"));
        dto.setSalePrice(Money.of("15"));
        dto.setMarketPrice(Money.of("20"));
        dto.setUnitPrice(Money.of("25"));
        dto.getExpand().setCategoryName("类目A");
        dto.getExpand().setAccountName("供应商A");

        SpuAuditRes res = TransferUtils.transfer(dto, SpuAuditRes.class);

        // 同类型枚举直拷: 修复前 state 会等于 SALE.ordinal()=3
        assertEquals(SpuEnum.State.SALE, res.getState());
        assertEquals(AuditEnum.State.SUCCESS, res.getAuditState());

        JsonNode node = mapper.readTree(mapper.writeValueAsString(res));
        assertTrue(node.get("state").isNumber(), "state 应下发数字 code");
        assertEquals(SpuEnum.State.SALE.getCode(), node.get("state").asInt());
        assertEquals(AuditEnum.State.SUCCESS.getCode(), node.get("auditState").asInt());
        // Money 按下发口径为元字符串
        assertEquals("10.00", node.get("supplyPrice").asText());
        assertEquals("15.00", node.get("salePrice").asText());
        // expand 经 @JsonUnwrapped 平展到顶层 (前端 parseSpuRow 直接读 accountName/categoryName)
        assertEquals("供应商A", node.get("accountName").asText());
        assertEquals("类目A", node.get("categoryName").asText());
    }

    @Test
    @DisplayName("审核列表 SpuAuditRes: 全部状态逐值回显 code")
    void transfer_allStates_shouldMatchCode() {
        for (SpuEnum.State state : SpuEnum.State.values()) {
            SpuDTO dto = new SpuDTO();
            dto.setState(state);
            dto.setAuditState(AuditEnum.State.AUDITING);
            SpuAuditRes res = TransferUtils.transfer(dto, SpuAuditRes.class);
            assertEquals(state, res.getState(), "state 应原样保留: " + state);
            assertEquals(state.getCode(), res.getState().getCode());
        }
    }

    @Test
    @DisplayName("商品列表 SpuVO: sellNum 只返回真实销量, 不再输出 saleNum 键")
    void spuVo_shouldReturnRealSellNumOnly() throws Exception {
        SpuVO vo = new SpuVO();
        vo.setId(2002L);
        vo.setName("测试商品");
        vo.setSellNum(7);
        vo.getExpand().setVirtualSaleNum(5);

        JsonNode node = mapper.readTree(mapper.writeValueAsString(vo));
        // 字段存真实 7, getter 不再叠加虚拟
        assertEquals(7, node.get("sellNum").asInt());
        assertEquals(7, vo.getSellNum());
        // 用户裁决: saleNum 字段/键已删除
        assertFalse(node.has("saleNum"), "不应再输出 saleNum 键");
        // 纯 Jackson 不是 Web 出参, SpuExpandVO 字段流程保持不变
        assertEquals(5, node.get("virtualSaleNum").asInt());
    }

    @Test
    @DisplayName("商品列表 SpuVO: 未回填销量时 sellNum 为 null")
    void spuVo_withoutSellNum_shouldStayNull() throws Exception {
        SpuVO vo = new SpuVO();
        vo.setId(2003L);

        assertNull(vo.getSellNum());
        JsonNode node = mapper.readTree(mapper.writeValueAsString(vo));
        assertTrue(node.get("sellNum").isNull());
        assertFalse(node.has("saleNum"));
    }

    @Test
    @DisplayName("商品列表 SpuVO: 建议零售价区间平展输出, stock 为 SKU 库存和")
    void spuVo_shouldOutputUnitPriceRangeAndStock() throws Exception {
        SpuVO vo = new SpuVO();
        vo.setId(2004L);
        vo.getExpand().setUnitPriceBegan(Money.of("10"));
        vo.getExpand().setUnitPriceEnd(Money.of("30"));
        vo.setSkuList(List.of(skuWithStock(5), skuWithStock(7)));

        JsonNode node = mapper.readTree(mapper.writeValueAsString(vo));
        // expand 经 @JsonUnwrapped 平展, 前端 pickYuan 直接读 unitPriceBegan/End (元字符串)
        assertEquals("10.00", node.get("unitPriceBegan").asText());
        assertEquals("30.00", node.get("unitPriceEnd").asText());
        assertFalse(node.has("expand"), "expand 应平展, 不保留嵌套键");
        // 总库存计算 getter 输出 stock 键 = SKU 库存和
        assertEquals(12, node.get("stock").asInt());
    }

    @Test
    @DisplayName("商品列表 SpuVO: 单规格建议零售价区间起止相等")
    void spuVo_singleSku_unitPriceRangeEqual() throws Exception {
        SpuVO vo = new SpuVO();
        vo.setId(2005L);
        vo.getExpand().setUnitPriceBegan(Money.of("15"));
        vo.getExpand().setUnitPriceEnd(Money.of("15"));
        vo.setSkuList(List.of(skuWithStock(3)));

        JsonNode node = mapper.readTree(mapper.writeValueAsString(vo));
        assertEquals("15.00", node.get("unitPriceBegan").asText());
        assertEquals("15.00", node.get("unitPriceEnd").asText());
        assertEquals(3, node.get("stock").asInt());
    }

    @Test
    @DisplayName("商品列表 SpuVO: 无建议零售价时区间为空, 无 SKU 时 stock 为 0")
    void spuVo_withoutUnitPrice_rangeNull() throws Exception {
        SpuVO vo = new SpuVO();
        vo.setId(2006L);

        JsonNode node = mapper.readTree(mapper.writeValueAsString(vo));
        assertTrue(node.get("unitPriceBegan").isNull());
        assertTrue(node.get("unitPriceEnd").isNull());
        assertEquals(0, node.get("stock").asInt());
    }

    private static SkuVO skuWithStock(Integer stock) {
        SkuVO sku = new SkuVO();
        sku.setStock(stock);
        return sku;
    }
}
