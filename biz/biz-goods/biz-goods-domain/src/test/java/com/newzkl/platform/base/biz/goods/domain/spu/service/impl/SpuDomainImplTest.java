package com.newzkl.platform.base.biz.goods.domain.spu.service.impl;

import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.biz.goods.model.goods.dto.video.MaterialVideoDTO;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SkuReq;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuReq;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.AccountBriefApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.EventApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.MaterialVideoApi;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuCategoryRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuExpandVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.vo.MaterialInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code SpuDomainImpl} 审核态 CAS 跃迁测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring/DB。锁定提交/通过/拒绝/终止四段均为
 * 「条件更新 + 0 行抛 AUDIT_STATE」, 用于拦截重复提交(重复扣商品位)与重复审核(重复退位/重复改价)。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SPU 领域服务审核态流转")
class SpuDomainImplTest {

    private static final Long SPU_ID = 30001L;

    private static final Long ACCOUNT_ID = 90001L;

    @Mock
    private SpuRepository spuRepository;

    @Mock
    private SpuCategoryRepository spuCategoryRepository;

    @Mock
    private BrandRepository brandRepository;

    @Mock
    private EventApi eventApi;

    @Mock
    private DistributionApi distributionApi;

    @Mock
    private AccountBriefApi accountBriefApi;

    @Mock
    private MaterialVideoApi materialVideoApi;

    @Mock
    private DictApi dictApi;

    private SpuDomainImpl spuDomain;

    @BeforeEach
    void setUp() {
        spuDomain = new SpuDomainImpl(spuRepository, spuCategoryRepository, brandRepository,
                eventApi, distributionApi, accountBriefApi, materialVideoApi, dictApi, null,
                SpuDomainImplTestSupport.spuAssembler());
    }

    /**
     * 提交成功: CAS 期望态为 未提交/已拒绝/已终止, 置待审核
     */
    @Test
    @DisplayName("提交审核: 仅 CUSTOM/FAIL/STOP 可流转")
    void spuSubmitSuccess() {
        when(spuRepository.spuAuditStateEdit(any(), eq(List.of(AuditEnum.State.CUSTOM,
                AuditEnum.State.FAIL, AuditEnum.State.STOP)), eq(false))).thenReturn(1);

        spuDomain.spuSubmit(SPU_ID);

        SpuDTO saved = captureAuditEdit();
        assertEquals(SPU_ID, saved.getId());
        assertEquals(AuditEnum.State.AUDITING, saved.getAuditState());
    }

    /**
     * 重复提交: CAS 0 行抛 AUDIT_STATE (调用方因此不会再扣商品位)
     */
    @Test
    @DisplayName("提交审核: CAS 未命中抛 AUDIT_STATE")
    void spuSubmitLostRace() {
        when(spuRepository.spuAuditStateEdit(any(), any(), anyBoolean())).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class, () -> spuDomain.spuSubmit(SPU_ID));

        assertTrue(ex.equalsCode(SpuErrorCode.AUDIT_STATE));
    }

    /**
     * 拒绝成功: 仅待审核可拒绝, 记原因并发拒绝事件
     */
    @Test
    @DisplayName("审核拒绝: 仅 AUDITING 可流转并发事件")
    void spuAuditFailSuccess() {
        SpuVO spu = spu();
        when(spuRepository.spuAuditStateEdit(any(), eq(List.of(AuditEnum.State.AUDITING)), eq(false))).thenReturn(1);

        spuDomain.spuAuditFail(spu, "图片不清晰");

        SpuDTO saved = captureAuditEdit();
        assertEquals(AuditEnum.State.FAIL, saved.getAuditState());
        assertEquals("图片不清晰", saved.getLastRefuseReason());
        verify(eventApi).publishSpuAuditRefuse(SPU_ID, ACCOUNT_ID);
    }

    /**
     * 重复拒绝: CAS 0 行抛错, 不发事件 (调用方不会重复退位)
     */
    @Test
    @DisplayName("审核拒绝: CAS 未命中抛 AUDIT_STATE 不发事件")
    void spuAuditFailLostRace() {
        when(spuRepository.spuAuditStateEdit(any(), eq(List.of(AuditEnum.State.AUDITING)), eq(false))).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spuDomain.spuAuditFail(spu(), "原因"));

        assertTrue(ex.equalsCode(SpuErrorCode.AUDIT_STATE));
        verify(eventApi, never()).publishSpuAuditRefuse(any(), any());
    }

    /**
     * 终止成功: 仅待审核可终止, 发终止事件
     */
    @Test
    @DisplayName("审核终止: 仅 AUDITING 可流转并发事件")
    void spuAuditStopSuccess() {
        when(spuRepository.spuAuditStateEdit(any(), eq(List.of(AuditEnum.State.AUDITING)), eq(false))).thenReturn(1);

        spuDomain.spuAuditStop(spu());

        assertEquals(AuditEnum.State.STOP, captureAuditEdit().getAuditState());
        verify(eventApi).publishSpuAuditStop(SPU_ID, ACCOUNT_ID);
    }

    /**
     * 重复终止: CAS 0 行抛错
     */
    @Test
    @DisplayName("审核终止: CAS 未命中抛 AUDIT_STATE")
    void spuAuditStopLostRace() {
        when(spuRepository.spuAuditStateEdit(any(), any(), anyBoolean())).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class, () -> spuDomain.spuAuditStop(spu()));

        assertTrue(ex.equalsCode(SpuErrorCode.AUDIT_STATE));
    }

    /**
     * 通过成功: 仅待审核可通过, 置 SALE/SUCCESS 并发通过事件, 同时清空上次拒绝原因
     */
    @Test
    @DisplayName("审核通过: 仅 AUDITING 可流转, 置 SALE/SUCCESS 并清拒绝原因")
    void spuAuditSuccessSuccess() {
        when(spuRepository.spuAuditStateEdit(any(), eq(List.of(AuditEnum.State.AUDITING)), eq(true))).thenReturn(1);

        spuDomain.spuAuditSuccess(spu(), Map.of());

        SpuDTO saved = captureAuditEdit();
        assertEquals(AuditEnum.State.SUCCESS, saved.getAuditState());
        assertEquals(SpuEnum.State.SALE, saved.getState());
        verify(eventApi).publishSpuAuditPass(SPU_ID, ACCOUNT_ID);
        verify(materialVideoApi).passSpuVideos(SPU_ID);
        // 通过时须显式清空拒绝原因 (updateById 跳过 null 字段)
        verify(spuRepository).spuAuditStateEdit(any(), eq(List.of(AuditEnum.State.AUDITING)), eq(true));
    }

    /**
     * 平台改价: 改价 SKU 落库, SPU 主表销售价与 expand 区间按全量 SKU 极值刷新
     */
    @Test
    @DisplayName("审核通过: 平台改价同步 SKU 与 SPU 主表销售价")
    void spuAuditSuccessWithPriceChange() {
        when(spuRepository.spuAuditStateEdit(any(), eq(List.of(AuditEnum.State.AUDITING)), eq(true))).thenReturn(1);

        SpuVO spu = spu();
        spu.getExpand().setCategoryName("分类A");
        SkuVO sku1 = new SkuVO();
        sku1.setId(1L);
        sku1.setSalePrice(Money.of("10"));
        sku1.setSupplyPrice(Money.of("5"));
        sku1.setMarketPrice(Money.of("20"));
        SkuVO sku2 = new SkuVO();
        sku2.setId(2L);
        sku2.setSalePrice(Money.of("12"));
        sku2.setSupplyPrice(Money.of("6"));
        sku2.setMarketPrice(Money.of("40"));
        spu.setSkuList(List.of(sku1, sku2));

        spuDomain.spuAuditSuccess(spu, Map.of(1L, "8"));

        SpuDTO saved = captureAuditEdit();
        // 主表销售价与区间起点同源, 均取全量 SKU 最小销售价 (改后价优先)
        assertEquals(Money.of("8"), saved.getSalePrice());
        assertEquals(Money.of("8"), saved.getExpand().getSalePriceBegan());
        assertEquals(Money.of("12"), saved.getExpand().getSalePriceEnd());
        assertEquals(Money.of("5"), saved.getExpand().getSupplierPriceBegan());
        assertEquals(Money.of("6"), saved.getExpand().getSupplierPriceEnd());
        // maxProfit = max(20-8, 40-12)
        assertEquals(Money.of("28"), saved.getMaxProfit());
        // 原 expand 快照随整列写回保留
        assertEquals("分类A", saved.getExpand().getCategoryName());

        ArgumentCaptor<SkuDTO> skuCaptor = ArgumentCaptor.forClass(SkuDTO.class);
        verify(spuRepository).skuUpdate(skuCaptor.capture());
        assertEquals(1L, skuCaptor.getValue().getId());
        assertEquals(Money.of("8"), skuCaptor.getValue().getSalePrice());
    }

    /**
     * SKU 变更后 SPU 冗余价格须按库内全量 SKU 重算, 不能只看本次提交子集
     */
    @Test
    @DisplayName("SPU 更新: SKU 变更后按全量 SKU 重算价格区间")
    void spuUpdateShouldRecalcStatisticsWithAllSku() {
        SkuDTO existing = new SkuDTO();
        existing.setId(1L);
        SkuDTO full1 = new SkuDTO();
        full1.setId(1L);
        full1.setSalePrice(Money.of("10"));
        full1.setSupplyPrice(Money.of("5"));
        full1.setMarketPrice(Money.of("20"));
        full1.setUnitPrice(Money.of("30"));
        SkuDTO full2 = new SkuDTO();
        full2.setId(2L);
        full2.setSalePrice(Money.of("8"));
        full2.setSupplyPrice(Money.of("4"));
        full2.setMarketPrice(Money.of("18"));
        full2.setUnitPrice(Money.of("28"));
        when(spuRepository.skuVOList(any())).thenReturn(List.of(existing), List.of(full1, full2));
        SpuDTO current = new SpuDTO();
        current.setId(SPU_ID);
        current.setState(SpuEnum.State.DOWN);
        when(spuRepository.detail(SPU_ID)).thenReturn(current);

        SkuDTO changed = new SkuDTO();
        changed.setId(1L);
        changed.setSalePrice(Money.of("10"));
        changed.setSupplyPrice(Money.of("5"));
        changed.setMarketPrice(Money.of("20"));
        changed.setUnitPrice(Money.of("30"));
        SpuDTO cmd = new SpuDTO();
        cmd.setId(SPU_ID);
        cmd.setSkuList(List.of(changed));

        spuDomain.spuUpdate(cmd);

        ArgumentCaptor<SpuDTO> captor = ArgumentCaptor.forClass(SpuDTO.class);
        verify(spuRepository).spuUpdate(captor.capture());
        SpuDTO saved = captor.getValue();
        assertEquals(Money.of("8"), saved.getSalePrice());
        assertEquals(Money.of("8"), saved.getExpand().getSalePriceBegan());
        assertEquals(Money.of("10"), saved.getExpand().getSalePriceEnd());
        assertEquals(Money.of("4"), saved.getSupplyPrice());
        assertEquals(Money.of("4"), saved.getExpand().getSupplierPriceBegan());
        assertEquals(Money.of("5"), saved.getExpand().getSupplierPriceEnd());
        assertEquals(Money.of("18"), saved.getMarketPrice());
        assertEquals(Money.of("18"), saved.getExpand().getMarketPriceBegan());
        assertEquals(Money.of("20"), saved.getExpand().getMarketPriceEnd());
        assertEquals(Money.of("28"), saved.getUnitPrice());
        assertEquals(Money.of("10"), saved.getMaxProfit());
        // 非在架 SKU 变更退化为 sku:edit, 供 OpenApi 下游感知
        verify(eventApi).publishSkuEdit(eq(SPU_ID), eq(List.of(1L)));
    }

    /**
     * 重复通过: CAS 0 行抛错, 不再改价/发事件
     */
    @Test
    @DisplayName("审核通过: CAS 未命中抛 AUDIT_STATE 不发事件")
    void spuAuditSuccessLostRace() {
        when(spuRepository.spuAuditStateEdit(any(), eq(List.of(AuditEnum.State.AUDITING)), eq(true))).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spuDomain.spuAuditSuccess(spu(), Map.of()));

        assertTrue(ex.equalsCode(SpuErrorCode.AUDIT_STATE));
        verify(eventApi, never()).publishSpuAuditPass(any(), any());
    }

    /**
     * 列表: 平台/供应商直接使用存储销量
     */
    @Test
    @DisplayName("商品列表: 平台读取 spu.sell_num 存储值")
    void querySpuPage_shouldReturnStoredSellNum() {
        SpuDTO dto = new SpuDTO();
        dto.setId(SPU_ID);
        dto.setSellNum(7);
        dto.getExpand().setVirtualSaleNum(5);
        Page<SpuDTO> page = new Page<>(1, 10, 1);
        page.setRecords(new ArrayList<>(List.of(dto)));
        when(spuRepository.querySpuPage(any())).thenReturn(page);
        when(materialVideoApi.spuIdsWithVideos(any())).thenReturn(List.of());
        SecurityContextHolder.set(TokenConstants.REQUEST_CLIENT, "admin");
        try {
            Page<SpuVO> result = spuDomain.querySpuPage(new SpuQuery());

            SpuVO vo = result.getRecords().get(0);
            assertEquals(7, vo.getSellNum());
        } finally {
            SecurityContextHolder.remove();
        }
    }

    @Test
    @DisplayName("商品列表: 存储销量为空时沿用 0 兜底")
    void querySpuPage_shouldKeepZeroWhenNoSalesHit() {
        SpuDTO dto = new SpuDTO();
        dto.setId(SPU_ID);
        dto.getExpand().setVirtualSaleNum(5);
        Page<SpuDTO> page = new Page<>(1, 10, 1);
        page.setRecords(new ArrayList<>(List.of(dto)));
        when(spuRepository.querySpuPage(any())).thenReturn(page);
        when(materialVideoApi.spuIdsWithVideos(any())).thenReturn(List.of());
        SecurityContextHolder.set(TokenConstants.REQUEST_CLIENT, "admin");
        try {
            Page<SpuVO> result = spuDomain.querySpuPage(new SpuQuery());

            assertEquals(0, result.getRecords().get(0).getSellNum());
        } finally {
            SecurityContextHolder.remove();
        }
    }

    @Test
    @DisplayName("商品列表: 渠道商按店铺行销量汇总")
    void querySpuPage_channel_shouldAggregateStoreGoodsSellNum() {
        SpuDTO dto = new SpuDTO();
        dto.setId(SPU_ID);
        dto.setSellNum(100);
        Page<SpuDTO> page = new Page<>(1, 10, 1);
        page.setRecords(new ArrayList<>(List.of(dto)));
        when(spuRepository.querySpuPage(any())).thenReturn(page);
        when(materialVideoApi.spuIdsWithVideos(any())).thenReturn(List.of());
        when(distributionApi.getDistributedGoodsIdList(ACCOUNT_ID)).thenReturn(List.of());
        when(distributionApi.channelSpuSellNum(ACCOUNT_ID, List.of(SPU_ID))).thenReturn(Map.of(SPU_ID, 7));
        SecurityContextHolder.set(TokenConstants.REQUEST_CLIENT, "channel");
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, String.valueOf(ACCOUNT_ID));
        try {
            Page<SpuVO> result = spuDomain.querySpuPage(new SpuQuery());

            assertEquals(7, result.getRecords().get(0).getSellNum());
        } finally {
            SecurityContextHolder.remove();
        }
    }

    @Test
    @DisplayName("商品列表: 渠道商无铺货行时销量为 0")
    void querySpuPage_channel_shouldReturnZeroWhenNoDistribution() {
        SpuDTO dto = new SpuDTO();
        dto.setId(SPU_ID);
        dto.setSellNum(100);
        Page<SpuDTO> page = new Page<>(1, 10, 1);
        page.setRecords(new ArrayList<>(List.of(dto)));
        when(spuRepository.querySpuPage(any())).thenReturn(page);
        when(materialVideoApi.spuIdsWithVideos(any())).thenReturn(List.of());
        when(distributionApi.getDistributedGoodsIdList(ACCOUNT_ID)).thenReturn(List.of());
        when(distributionApi.channelSpuSellNum(ACCOUNT_ID, List.of(SPU_ID))).thenReturn(Map.of());
        SecurityContextHolder.set(TokenConstants.REQUEST_CLIENT, "channel");
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, String.valueOf(ACCOUNT_ID));
        try {
            Page<SpuVO> result = spuDomain.querySpuPage(new SpuQuery());

            assertEquals(0, result.getRecords().get(0).getSellNum());
        } finally {
            SecurityContextHolder.remove();
        }
    }

    /**
     * 自动编码撞唯一索引后重新生成并重试
     */
    @Test
    @DisplayName("SPU 创建: 自动编码撞唯一索引后重试")
    void spuCreate_shouldRetryWhenGeneratedCodeConflicts() {
        SpuDTO cmd = new SpuDTO();
        cmd.setAccountId(ACCOUNT_ID);
        cmd.setChannelType(SpuEnum.ChannelType.SELECTION);
        SkuDTO sku = new SkuDTO();
        sku.setSupplyPrice(Money.of("5"));
        cmd.setSkuList(List.of(sku));

        List<String> codes = new ArrayList<>();
        when(spuRepository.spuSave(any())).thenAnswer(invocation -> {
            SpuDTO saved = invocation.getArgument(0);
            codes.add(saved.getCode());
            if (codes.size() == 1) {
                throw new DuplicateKeyException("uk_spu_code");
            }
            return 123L;
        });

        Long spuId = spuDomain.spuCreate(createRequest(cmd));

        assertEquals(123L, spuId);
        assertEquals(2, codes.size());
        assertTrue(codes.get(0).matches("P\\d{12}"), "首次编码格式错误: " + codes.get(0));
        assertTrue(codes.get(1).matches("P\\d{12}"), "重试编码格式错误: " + codes.get(1));
        assertNotEquals(codes.get(0), codes.get(1), "重试应生成新编码");
        verify(spuRepository, times(2)).spuSave(any());
    }

    @Test
    @DisplayName("SPU 创建: SKU 顶层外部商品编码原样保存")
    @SuppressWarnings("unchecked")
    void spuCreate_shouldSaveSkuItemCode() {
        SpuDTO cmd = new SpuDTO();
        cmd.setAccountId(ACCOUNT_ID);
        cmd.setChannelType(SpuEnum.ChannelType.SELECTION);
        SkuDTO coded = new SkuDTO();
        coded.setSupplyPrice(Money.of("5"));
        coded.setItemCode("MERCHANT-001");
        SkuDTO uncoded = new SkuDTO();
        uncoded.setSupplyPrice(Money.of("6"));
        cmd.setSkuList(List.of(coded, uncoded));
        when(spuRepository.spuSave(any())).thenReturn(123L);

        spuDomain.spuCreate(createRequest(cmd));

        ArgumentCaptor<List<SkuDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(spuRepository).skuListSave(captor.capture());
        List<SkuDTO> saved = captor.getValue();
        assertEquals("MERCHANT-001", saved.get(0).getItemCode());
        assertEquals(null, saved.get(1).getItemCode());
        assertTrue(saved.get(0).getCode().matches("P\\d{12}-001"));
        assertTrue(saved.get(1).getCode().matches("P\\d{12}-002"));
    }

    @Test
    @DisplayName("SPU 创建: 素材按入参顺序解析为视频地址")
    void spuCreate_shouldAppendMarketingVideo() {
        SpuReq request = marketingRequest();
        MaterialInfo selected = new MaterialInfo();
        selected.setId(80001L);
        MaterialInfo uploaded = new MaterialInfo();
        uploaded.setUrl("https://cdn.example/upload.mp4");
        request.setVideo(List.of(selected, uploaded));
        MaterialVideoDTO reused = new MaterialVideoDTO();
        reused.setId(80001L);
        reused.setUrl("https://cdn.example/selected.mp4");
        MaterialVideoDTO created = new MaterialVideoDTO();
        created.setId(80002L);
        created.setUrl("https://cdn.example/upload.mp4");
        when(spuRepository.spuSave(any())).thenReturn(SPU_ID);
        when(materialVideoApi.prepareSpuVideo(ACCOUNT_ID, selected)).thenReturn(reused);
        when(materialVideoApi.prepareSpuVideo(ACCOUNT_ID, uploaded)).thenReturn(created);

        assertEquals(SPU_ID, spuDomain.spuCreate(request));

        verify(materialVideoApi).appendSpuVideoRelations(ACCOUNT_ID, SPU_ID, List.of(80001L, 80002L));
        ArgumentCaptor<SpuDTO> captor = ArgumentCaptor.forClass(SpuDTO.class);
        verify(spuRepository).spuSave(captor.capture());
        assertEquals(SpuEnum.ChannelType.SELECTION, captor.getValue().getChannelType());
        assertEquals(SpuEnum.State.STORE, captor.getValue().getState());
        assertEquals(List.of("https://cdn.example/selected.mp4", "https://cdn.example/upload.mp4"),
                captor.getValue().getVideo(), "仅保存解析后的实际视频地址");
    }

    @Test
    @DisplayName("SPU 创建: 未选素材时不追加视频")
    void spuCreate_shouldKeepVideosWhenMaterialAbsent() {
        SpuReq request = marketingRequest();
        when(spuRepository.spuSave(any())).thenReturn(SPU_ID);

        assertEquals(SPU_ID, spuDomain.spuCreate(request));

        verify(materialVideoApi, never()).prepareSpuVideo(any(), any());
        verify(materialVideoApi, never()).appendSpuVideoRelations(any(), any(), any());
    }

    @Test
    @DisplayName("SPU 创建: 素材绑定失败向外传播异常")
    void spuCreate_shouldPropagateMaterialFailure() {
        SpuReq request = marketingRequest();
        MaterialInfo selected = new MaterialInfo();
        selected.setId(80001L);
        request.setVideo(List.of(selected));
        when(materialVideoApi.prepareSpuVideo(ACCOUNT_ID, selected))
                .thenThrow(new IllegalArgumentException("素材不属于当前账号"));

        assertThrows(IllegalArgumentException.class, () -> spuDomain.spuCreate(request));

        verify(materialVideoApi, never()).appendSpuVideoRelations(any(), any(), any());
        verify(spuRepository, never()).spuSave(any());
    }

    @Test
    @DisplayName("SPU 创建: 地址复用后再次修改同素材时拒绝不一致路径")
    void spuCreate_shouldRejectConflictingResolvedMaterialUrls() {
        SpuReq request = marketingRequest();
        MaterialInfo first = new MaterialInfo();
        first.setUrl("https://cdn.example/first.mp4");
        MaterialInfo second = new MaterialInfo();
        second.setId(80001L);
        second.setUrl("https://cdn.example/second.mp4");
        request.setVideo(List.of(first, second));
        MaterialVideoDTO initial = new MaterialVideoDTO();
        initial.setId(80001L);
        initial.setUrl("https://cdn.example/first.mp4");
        MaterialVideoDTO changed = new MaterialVideoDTO();
        changed.setId(80001L);
        changed.setUrl("https://cdn.example/second.mp4");
        when(materialVideoApi.prepareSpuVideo(ACCOUNT_ID, first)).thenReturn(initial);
        when(materialVideoApi.prepareSpuVideo(ACCOUNT_ID, second)).thenReturn(changed);

        assertThrows(BusinessException.class, () -> spuDomain.spuCreate(request));

        verify(spuRepository, never()).spuSave(any());
        verify(materialVideoApi, never()).appendSpuVideoRelations(any(), any(), any());
    }

    @Test
    @DisplayName("SPU 创建: 相同素材和路径可重复选择")
    void spuCreate_shouldAllowRepeatedMaterialWithSameUrl() {
        SpuReq request = marketingRequest();
        MaterialInfo first = new MaterialInfo();
        first.setId(80001L);
        first.setUrl("https://cdn.example/same.mp4");
        request.setVideo(List.of(first, first));
        MaterialVideoDTO prepared = new MaterialVideoDTO();
        prepared.setId(80001L);
        prepared.setUrl("https://cdn.example/same.mp4");
        when(materialVideoApi.prepareSpuVideo(ACCOUNT_ID, first)).thenReturn(prepared);
        when(spuRepository.spuSave(any())).thenReturn(SPU_ID);

        assertEquals(SPU_ID, spuDomain.spuCreate(request));

        ArgumentCaptor<SpuDTO> captor = ArgumentCaptor.forClass(SpuDTO.class);
        verify(spuRepository).spuSave(captor.capture());
        assertEquals(List.of("https://cdn.example/same.mp4", "https://cdn.example/same.mp4"),
                captor.getValue().getVideo());
    }

    @Test
    @DisplayName("SPU 创建: 请求边界拒绝空视频元素")
    void spuCreate_shouldRejectNullVideoElements() {
        SpuReq request = marketingRequest();
        request.setVideo(java.util.Collections.singletonList(null));
        assertThrows(BusinessException.class, () -> spuDomain.spuCreate(request));

        verify(materialVideoApi, never()).prepareSpuVideo(any(), any());
        verify(spuRepository, never()).spuSave(any());
    }

    private SpuReq marketingRequest() {
        SpuReq request = new SpuReq();
        request.setAccountId(ACCOUNT_ID);
        SkuReq sku = new SkuReq();
        sku.setSupplyPrice(Money.of("5"));
        request.setSkuList(List.of(sku));
        return request;
    }

    @Test
    @DisplayName("SKU 库存: 顶层编码存在的三方货盘禁止手工追加")
    void addStock_shouldRejectThirdPartySkuWithTopLevelItemCode() {
        SkuDTO sku = new SkuDTO();
        sku.setId(1L);
        sku.setSpuId(SPU_ID);
        sku.setAccountId(ACCOUNT_ID);
        sku.setItemCode("HDH-001");
        SkuExpandVO expand = new SkuExpandVO();
        expand.setChannelType("1101");
        sku.setExpand(expand);
        when(spuRepository.findSkuById(1L)).thenReturn(sku);

        assertThrows(BusinessException.class, () -> spuDomain.addStock(1L, 1, ACCOUNT_ID));

        verify(spuRepository, never()).addStock(any(), eq(1));
    }

    /**
     * 将既有创建样例适配为前端请求
     *
     * @param source 商品样例
     * @return 创建请求
     */
    private SpuReq createRequest(SpuDTO source) {
        SpuReq request =
                TransferUtils.transfer(source,
                        SpuReq.class, null, cn.hutool.core.bean.copier.CopyOptions.create().setIgnoreProperties("video"));
        request.setSkuList(TransferUtils.transfers(
                source.getSkuList(), SkuReq::new));
        return request;
    }

    /**
     * 构造待审核 SPU 视图
     *
     * @return SPU 视图
     */
    private SpuVO spu() {
        SpuVO spu = new SpuVO();
        spu.setId(SPU_ID);
        spu.setAccountId(ACCOUNT_ID);
        spu.setCode("SPU-001");
        spu.setSkuList(new ArrayList<>());
        return spu;
    }

    /**
     * 捕获条件更新的入参
     *
     * @return 待更新 DTO
     */
    private SpuDTO captureAuditEdit() {
        ArgumentCaptor<SpuDTO> captor = ArgumentCaptor.forClass(SpuDTO.class);
        verify(spuRepository).spuAuditStateEdit(captor.capture(), any(), anyBoolean());
        return captor.getValue();
    }
}
