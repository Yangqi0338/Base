package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.ChannelFacade;
import com.newzkl.platform.base.biz.account.facade.model.ChannelOutVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.AccountConfigFacade;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 订单域渠道商名称批量查询端口测试
 *
 * <p>过滤空 ID, 不带状态过滤以覆盖非开通渠道, 名称按 ID 映射</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单域渠道商名称批量查询端口")
class OrderChannelApiImplChannelNameTest {

    @Mock
    private ChannelFacade channelFacade;
    @Mock
    private AccountConfigFacade accountConfigFacade;
    @InjectMocks
    private ChannelApiImpl channelApi;

    @Test
    @DisplayName("过滤空ID按ID批量查询且不限制渠道状态")
    void shouldQueryByIdsAndMapNamesIgnoringNull() {
        ChannelOutVO first = new ChannelOutVO();
        first.setId(11L);
        first.setName("渠道商甲");
        ChannelOutVO second = new ChannelOutVO();
        second.setId(22L);
        second.setName("渠道商乙");
        when(channelFacade.channelList(any(ChannelRpcQuery.class))).thenReturn(List.of(first, second));

        Map<Long, String> result = channelApi.channelNameMap(Arrays.asList(11L, null, 22L));

        assertEquals(Map.of(11L, "渠道商甲", 22L, "渠道商乙"), result);
        ArgumentCaptor<ChannelRpcQuery> captor = ArgumentCaptor.forClass(ChannelRpcQuery.class);
        verify(channelFacade).channelList(captor.capture());
        assertEquals(List.of(11L, 22L), captor.getValue().getIdList());
        assertNull(captor.getValue().getState());
    }

    @Test
    @DisplayName("入参全部为空时不发起查询")
    void shouldReturnEmptyWithoutQueryWhenNoIds() {
        assertTrue(channelApi.channelNameMap(Arrays.asList(null, null)).isEmpty());
        verify(channelFacade, never()).channelList(any(ChannelRpcQuery.class));
    }
}
