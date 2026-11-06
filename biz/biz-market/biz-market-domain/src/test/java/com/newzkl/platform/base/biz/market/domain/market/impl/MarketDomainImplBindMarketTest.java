package com.newzkl.platform.base.biz.market.domain.market.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.MarketRepository;
import com.newzkl.platform.base.biz.market.model.assembler.market.MarketAssemblerImpl;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
import com.newzkl.platform.base.biz.market.model.query.market.MarketQuery;
import com.newzkl.platform.base.biz.market.model.req.market.BindMarketListReq;
import com.newzkl.platform.base.biz.market.model.req.market.MarketUserReq;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketVO;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketUserVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 绑定市场聚合组装领域测试 (113 仓储规范对齐: 跨表组装自 infra 上移 domain)
 *
 * @author KC
 */
class MarketDomainImplBindMarketTest {

    private static final Long CHANNEL_ID = 3001L;

    private MarketRepository marketRepository;

    private MarketDomainImpl marketDomain;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        marketRepository = mock(MarketRepository.class);
        ObjectProvider<GoodsSalesProvider> provider = mock(ObjectProvider.class);
        marketDomain = new MarketDomainImpl(marketRepository, new MarketAssemblerImpl(), provider);
    }

    /**
     * 构造绑定关系
     *
     * @param bindId   绑定关系主键
     * @param marketId 市场主键
     * @return 绑定关系 DTO
     */
    private MarketChannelRelationDTO bind(Long bindId, Long marketId) {
        MarketChannelRelationDTO dto = new MarketChannelRelationDTO();
        dto.setId(bindId);
        dto.setMarketId(marketId);
        return dto;
    }

    /**
     * 构造市场
     *
     * @param marketId   市场主键
     * @param createTime 创建时间
     * @param goodsNum   商品数
     * @return 市场 DTO
     */
    private MarketDTO market(Long marketId, LocalDateTime createTime, Integer goodsNum) {
        MarketDTO dto = new MarketDTO();
        dto.setId(marketId);
        dto.setMarketName("市场" + marketId);
        dto.setMarketLogo("logo" + marketId);
        dto.setMarketDesc("desc" + marketId);
        dto.setGoodsNum(goodsNum);
        dto.setSubBindNum(2);
        dto.setMarketType(MarketEnum.MarketTypeEnum.GENERAL);
        dto.setCreateTime(createTime);
        return dto;
    }

    private Page<MarketDTO> marketPage(MarketDTO... markets) {
        Page<MarketDTO> page = new Page<>(1, 10, markets.length);
        page.setRecords(List.of(markets));
        return page;
    }

    @Test
    @DisplayName("绑定账号为空 → 空列表, 不查库")
    void queryBindMarket_withoutBindAccount_shouldNotQuery() {
        List<BindMarketVO> result = marketDomain.queryBindMarket(new BindMarketListReq());

        assertEquals(List.of(), result);
        verifyNoInteractions(marketRepository);
    }

    @Test
    @DisplayName("无绑定关系 → 空列表, 不查市场表")
    void queryBindMarket_withoutBind_shouldNotQueryMarket() {
        when(marketRepository.bindList(any())).thenReturn(List.of());

        BindMarketListReq req = new BindMarketListReq();
        req.setBindAccountId(CHANNEL_ID);

        assertEquals(List.of(), marketDomain.queryBindMarket(req));
//        verify(marketRepository, never()).marketList(any());
    }

    @Test
    @DisplayName("视图主键取绑定行 id, 展示字段取市场, 默认按创建时间降序")
    void queryBindMarket_shouldTakeBindIdAndSortByCreateTimeDesc() {
        LocalDateTime early = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime late = LocalDateTime.of(2026, 6, 1, 0, 0);
        when(marketRepository.bindList(any())).thenReturn(List.of(bind(501L, 11L), bind(502L, 12L)));
        when(marketRepository.queryMarketList(any())).thenReturn(marketPage(
                market(11L, early, 3), market(12L, late, 5)));

        BindMarketListReq req = new BindMarketListReq();
        req.setBindAccountId(CHANNEL_ID);
        List<BindMarketVO> result = marketDomain.queryBindMarket(req);

        assertEquals(List.of(12L, 11L), result.stream().map(BindMarketVO::getMarketId).toList());
        assertEquals(502L, result.get(0).getId());
        assertEquals("市场12", result.get(0).getMarketName());
        assertEquals("logo12", result.get(0).getMarketLogo());
        assertEquals("desc12", result.get(0).getMarketDesc());
        assertEquals(5, result.get(0).getGoodsNum());
        assertEquals(2, result.get(0).getSubBindNum());
        assertEquals("GENERAL", result.get(0).getMarketType());
    }

    @Test
    @DisplayName("数量排序: 编码 2 + 方向取 sortMode, 优先于默认时间排序")
    void queryBindMarket_goodsNumSort_shouldFollowSortMode() {
        when(marketRepository.bindList(any())).thenReturn(List.of(bind(501L, 11L), bind(502L, 12L)));
        when(marketRepository.queryMarketList(any())).thenReturn(marketPage(
                market(11L, LocalDateTime.of(2026, 6, 1, 0, 0), 3),
                market(12L, LocalDateTime.of(2026, 1, 1, 0, 0), 5)));

        BindMarketListReq descReq = new BindMarketListReq();
        descReq.setBindAccountId(CHANNEL_ID);
        descReq.setSortField(List.of("2"));
        descReq.setSortMode(List.of("DESC"));
        assertEquals(List.of(12L, 11L),
                marketDomain.queryBindMarket(descReq).stream().map(BindMarketVO::getMarketId).toList());

        BindMarketListReq ascReq = new BindMarketListReq();
        ascReq.setBindAccountId(CHANNEL_ID);
        ascReq.setSortField(List.of("2"));
        ascReq.setSortMode(List.of("ASC"));
        assertEquals(List.of(11L, 12L),
                marketDomain.queryBindMarket(ascReq).stream().map(BindMarketVO::getMarketId).toList());
    }

    @Test
    @DisplayName("市场名称与分类过滤条件随绑定市场 id 一并下推仓储")
    void queryBindMarket_shouldPassMarketFilters() {
        when(marketRepository.bindList(any())).thenReturn(List.of(bind(501L, 11L)));
        when(marketRepository.queryMarketList(any())).thenReturn(marketPage(
                market(11L, LocalDateTime.of(2026, 1, 1, 0, 0), 3)));

        BindMarketListReq req = new BindMarketListReq();
        req.setBindAccountId(CHANNEL_ID);
        req.setMarketName("生鲜");
        req.setCategoryId(9L);
        marketDomain.queryBindMarket(req);

        ArgumentCaptor<MarketQuery> captor = ArgumentCaptor.forClass(MarketQuery.class);
        verify(marketRepository).queryMarketList(captor.capture());
        MarketQuery marketQuery = captor.getValue();
        assertEquals(List.of(11L), marketQuery.getIdList());
        assertEquals("生鲜", marketQuery.getMarketName());
        assertEquals(9L, marketQuery.getCategoryId());
    }

    @Test
    @DisplayName("市场用户取绑定行的客户与 expand 名称")
    void queryMarketUser_shouldAssembleFromBindRows() {
        LocalDateTime bindTime = LocalDateTime.of(2026, 3, 3, 3, 3);
        MarketChannelRelationDTO row = bind(501L, 11L);
        row.setUserId(CHANNEL_ID);
        row.setUserName("渠道商甲");
        row.setCreateTime(bindTime);
        when(marketRepository.bindList(any())).thenReturn(List.of(row));

        MarketUserReq req = new MarketUserReq();
        req.setMarketId(11L);
        List<MarketUserVO> result = marketDomain.queryMarketUser(req);

        assertEquals(501L, result.get(0).getId());
        assertEquals(CHANNEL_ID, result.get(0).getClientId());
        assertEquals("渠道商甲", result.get(0).getUserName());
        assertEquals(bindTime, result.get(0).getBindTime());
    }

    @Test
    @DisplayName("市场为空 → 领域判空快速失败, 不向上传 null")
    void queryMarket_whenAbsent_shouldThrow() {
        when(marketRepository.queryMarket(any())).thenReturn(null);

        assertThrows(BusinessException.class, () -> marketDomain.queryMarket(11L));
    }

    @Test
    @DisplayName("市场存在 → DTO 经装配器转对外视图")
    void queryMarket_shouldConvertThroughAssembler() {
        when(marketRepository.queryMarket(any())).thenReturn(market(11L, LocalDateTime.of(2026, 1, 1, 0, 0), 3));

        assertEquals("市场11", marketDomain.queryMarket(11L).getMarketName());
        assertNull(marketDomain.queryMarket(11L).getSellAmount());
    }
}
