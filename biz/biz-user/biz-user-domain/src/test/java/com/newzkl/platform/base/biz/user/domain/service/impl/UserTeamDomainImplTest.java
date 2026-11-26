package com.newzkl.platform.base.biz.user.domain.service.impl;

import com.newzkl.platform.base.biz.user.domain.adapt.api.AccountTeamApi;
import com.newzkl.platform.base.biz.user.model.team.enums.TeamTypeEnum;
import com.newzkl.platform.base.biz.user.model.team.res.TeamInviteePageRes;
import com.newzkl.platform.base.biz.user.model.team.res.TeamSummaryRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code UserTeamDomainImpl} 团队编排测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器。锁定: ①汇总直推/间推两 total 求和;
 * ②无邀请人不查邀请人昵称; ③明细按口径透传 port 结果</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("我的团队领域服务")
class UserTeamDomainImplTest {

    private static final Long ACCOUNT_ID = 1001L;
    private static final Long INVITER_ID = 2002L;

    @Mock
    private AccountTeamApi accountTeamApi;

    @InjectMocks
    private UserTeamDomainImpl userTeamDomain;

    private TeamInviteePageRes page(Long total) {
        TeamInviteePageRes res = new TeamInviteePageRes();
        res.setTotal(total);
        res.setList(Collections.emptyList());
        return res;
    }

    @Test
    @DisplayName("汇总: 直推/间推两 total 求和, inviterName 取邀请人昵称")
    void summaryFillsTotalAndInviterName() {
        when(accountTeamApi.inviteePage(eq(ACCOUNT_ID), eq(false), eq(1), eq(1))).thenReturn(page(288L));
        when(accountTeamApi.inviteePage(eq(ACCOUNT_ID), eq(true), eq(1), eq(1))).thenReturn(page(321L));
        when(accountTeamApi.inviteAccountId(ACCOUNT_ID)).thenReturn(INVITER_ID);
        when(accountTeamApi.nickname(INVITER_ID)).thenReturn("用户用户");

        TeamSummaryRes res = userTeamDomain.teamSummary(ACCOUNT_ID);

        assertEquals(609L, res.getTotal());
        assertEquals(288L, res.getDirectCount());
        assertEquals(321L, res.getIndirectCount());
        assertEquals("用户用户", res.getInviterName());
        verify(accountTeamApi).inviteePage(ACCOUNT_ID, false, 1, 1);
        verify(accountTeamApi).inviteePage(ACCOUNT_ID, true, 1, 1);
        verify(accountTeamApi).nickname(INVITER_ID);
    }

    @Test
    @DisplayName("汇总: 无邀请人时 inviterName 为 null 且不查昵称")
    void summarySkipsNicknameWithoutInviter() {
        when(accountTeamApi.inviteePage(eq(ACCOUNT_ID), anyBoolean(), eq(1), eq(1))).thenReturn(page(0L));
        when(accountTeamApi.inviteAccountId(ACCOUNT_ID)).thenReturn(null);

        TeamSummaryRes res = userTeamDomain.teamSummary(ACCOUNT_ID);

        assertEquals(0L, res.getTotal());
        assertEquals(0L, res.getDirectCount());
        assertEquals(0L, res.getIndirectCount());
        assertNull(res.getInviterName());
        verify(accountTeamApi, never()).nickname(any());
    }

    @Test
    @DisplayName("汇总: port 返回空页时 total 兜底 0")
    void summaryDefaultsZeroWhenPageNull() {
        when(accountTeamApi.inviteePage(eq(ACCOUNT_ID), anyBoolean(), eq(1), eq(1))).thenReturn(null);
        when(accountTeamApi.inviteAccountId(ACCOUNT_ID)).thenReturn(null);

        TeamSummaryRes res = userTeamDomain.teamSummary(ACCOUNT_ID);

        assertEquals(0L, res.getTotal());
        assertNull(res.getInviterName());
    }

    @Test
    @DisplayName("明细: 直推口径透传 port 分页结果")
    void inviteePagePassesThroughDirect() {
        TeamInviteePageRes expected = page(3L);
        when(accountTeamApi.inviteePage(eq(ACCOUNT_ID), eq(false), eq(2), eq(10))).thenReturn(expected);

        TeamInviteePageRes res = userTeamDomain.inviteePage(ACCOUNT_ID, TeamTypeEnum.DIRECT, 2, 10);

        assertSame(expected, res);
    }

    @Test
    @DisplayName("明细: 间推口径 secondLevel 透传 port")
    void inviteePagePassesThroughIndirect() {
        TeamInviteePageRes expected = page(7L);
        when(accountTeamApi.inviteePage(eq(ACCOUNT_ID), eq(true), eq(2), eq(10))).thenReturn(expected);

        TeamInviteePageRes res = userTeamDomain.inviteePage(ACCOUNT_ID, TeamTypeEnum.INDIRECT, 2, 10);

        assertSame(expected, res);
    }

    @Test
    @DisplayName("明细: 口径为空按直推")
    void inviteePageDefaultsDirectWhenTypeNull() {
        TeamInviteePageRes expected = page(0L);
        when(accountTeamApi.inviteePage(eq(ACCOUNT_ID), eq(false), eq(1), eq(10))).thenReturn(expected);

        TeamInviteePageRes res = userTeamDomain.inviteePage(ACCOUNT_ID, null, 1, 10);

        assertSame(expected, res);
    }
}
