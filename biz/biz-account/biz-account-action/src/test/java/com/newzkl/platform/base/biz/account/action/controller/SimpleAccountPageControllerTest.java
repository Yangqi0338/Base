package com.newzkl.platform.base.biz.account.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.model.req.SimpleAccountQuery;
import com.newzkl.platform.base.biz.account.model.res.SimpleAccountRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 简易账号分页入口契约测试
 */
@ExtendWith(MockitoExtension.class)
class SimpleAccountPageControllerTest {

    @Mock
    private AccountDomain accountDomain;

    @Test
    void simplePageBindsNicknameAndReturnsAccountSummary() throws Exception {
        SimpleAccountRes account = new SimpleAccountRes();
        account.setId(1001L);
        account.setPhone("13800000000");
        account.setNickname("渠道甲");
        Page<SimpleAccountRes> page = new Page<>(1, 10);
        page.setRecords(List.of(account));
        page.setTotal(1);
        when(accountDomain.simpleAccountPage(any())).thenReturn(page);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(
                new SimpleAccountController(accountDomain),
                new AccountController(null, null, null)
        ).build();

        mockMvc.perform(post("/user/account/simplePage")
                        .contentType("application/json")
                        .content("{\"nickname\":\"渠道\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].id").value(1001))
                .andExpect(jsonPath("$.data.records[0].phone").value("13800000000"))
                .andExpect(jsonPath("$.data.records[0].nickname").value("渠道甲"))
                .andExpect(jsonPath("$.data.records[0].username").doesNotExist())
                .andExpect(jsonPath("$.data.records[0].realName").doesNotExist());

        ArgumentCaptor<SimpleAccountQuery> captor = ArgumentCaptor.forClass(SimpleAccountQuery.class);
        verify(accountDomain).simpleAccountPage(captor.capture());
        assertEquals("渠道", captor.getValue().getNickname());
    }

    @Test
    void channelDropdownReturnsNotFound() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new ChannelController(null, null)).build();

        mockMvc.perform(get("/user/channel/dropdown"))
                .andExpect(status().isNotFound());
    }
}
