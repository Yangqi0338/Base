package com.newzkl.platform.base.biz.account.domain.service.impl;

import com.newzkl.platform.base.biz.account.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.FinanceConfigApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.account.domain.repository.ChannelRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.model.assembler.identity.ChannelAssembler;
import com.newzkl.platform.base.biz.account.model.req.ChannelReq;
import com.newzkl.platform.base.biz.account.model.vo.ChannelVO;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code ChannelClientDomainImpl} 渠道商修改测试
 *
 * <p>门店权限由否改为是且操作端为平台时开通门店, 其余组合均不动作。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("渠道商修改与门店开通")
class ChannelClientDomainImplTest {

    /** 渠道商账号ID */
    private static final Long CHANNEL_ID = 90001L;

    /** 渠道商仓储 */
    @Mock
    private ChannelRepository channelRepository;

    /** 渠道商装配器 */
    @Mock
    private ChannelAssembler channelAssembler;

    /** 账号域服务 */
    @Mock
    private AccountDomain accountDomain;

    /** 渠道商跨域端口 */
    @Mock
    private ChannelApi channelApi;

    /** 财务配置跨域端口 */
    @Mock
    private FinanceConfigApi financeConfigApi;

    /** 钱包跨域端口 */
    @Mock
    private PurseApi purseApi;

    /** 门店跨域端口 */
    @Mock
    private StoreApi storeApi;

    /** 被测域服务 */
    private ChannelClientDomainImpl channelClientDomain;

    @BeforeEach
    void setUp() {
        channelClientDomain = new ChannelClientDomainImpl(channelRepository, channelAssembler, accountDomain,
                channelApi, financeConfigApi, purseApi, storeApi);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.remove();
    }

    @Test
    @DisplayName("平台端将门店权限由否改为是时开通门店")
    void channelEditOpensStoreWhenPlatformGrantsPermission() {
        loginAs(AccountEnum.Client.ADMIN);
        ChannelReq req = request(CommonEnum.YesOrNo.YES, "测试门店");
        ChannelVO current = current(CommonEnum.YesOrNo.NO);
        when(channelRepository.channel(CHANNEL_ID)).thenReturn(current);
        when(channelAssembler.req2VO(req)).thenReturn(new ChannelVO());
        when(channelRepository.save(any(ChannelVO.class))).thenReturn(true);

        assertTrue(channelClientDomain.channelEdit(req));

        verify(storeApi).openStore(CHANNEL_ID, null, "测试门店", null);
    }

    @Test
    @DisplayName("原权限已为是时不重复开通")
    void channelEditKeepsStoreWhenPermissionAlreadyYes() {
        loginAs(AccountEnum.Client.ADMIN);
        ChannelReq req = request(CommonEnum.YesOrNo.YES, "测试门店");
        when(channelRepository.channel(CHANNEL_ID)).thenReturn(current(CommonEnum.YesOrNo.YES));
        when(channelAssembler.req2VO(req)).thenReturn(new ChannelVO());
        when(channelRepository.save(any(ChannelVO.class))).thenReturn(true);

        assertTrue(channelClientDomain.channelEdit(req));

        verifyNoInteractions(storeApi);
    }

    @Test
    @DisplayName("本次权限为否时不开通")
    void channelEditSkipsStoreWhenPermissionNo() {
        loginAs(AccountEnum.Client.ADMIN);
        ChannelReq req = request(CommonEnum.YesOrNo.NO, "测试门店");
        when(channelRepository.channel(CHANNEL_ID)).thenReturn(current(CommonEnum.YesOrNo.NO));
        when(channelAssembler.req2VO(req)).thenReturn(new ChannelVO());
        when(channelRepository.save(any(ChannelVO.class))).thenReturn(true);

        assertTrue(channelClientDomain.channelEdit(req));

        verifyNoInteractions(storeApi);
    }

    @Test
    @DisplayName("非平台端修改时不开通")
    void channelEditSkipsStoreForNonPlatformClient() {
        loginAs(AccountEnum.Client.CHANNEL);
        ChannelReq req = request(CommonEnum.YesOrNo.YES, "测试门店");
        when(channelRepository.channel(CHANNEL_ID)).thenReturn(current(CommonEnum.YesOrNo.NO));
        when(channelAssembler.req2VO(req)).thenReturn(new ChannelVO());
        when(channelRepository.save(any(ChannelVO.class))).thenReturn(true);

        assertTrue(channelClientDomain.channelEdit(req));

        verifyNoInteractions(storeApi);
    }

    @Test
    @DisplayName("无登录态的回调链路不开通")
    void channelEditSkipsStoreWithoutLoginContext() {
        ChannelReq req = request(CommonEnum.YesOrNo.YES, "测试门店");
        when(channelRepository.channel(CHANNEL_ID)).thenReturn(current(CommonEnum.YesOrNo.NO));
        when(channelAssembler.req2VO(req)).thenReturn(new ChannelVO());
        when(channelRepository.save(any(ChannelVO.class))).thenReturn(true);

        assertTrue(channelClientDomain.channelEdit(req));

        verifyNoInteractions(storeApi);
    }

    @Test
    @DisplayName("渠道商保存失败时不开通")
    void channelEditSkipsStoreWhenSaveFailed() {
        loginAs(AccountEnum.Client.ADMIN);
        ChannelReq req = request(CommonEnum.YesOrNo.YES, "测试门店");
        when(channelRepository.channel(CHANNEL_ID)).thenReturn(current(CommonEnum.YesOrNo.NO));
        when(channelAssembler.req2VO(req)).thenReturn(new ChannelVO());
        when(channelRepository.save(any(ChannelVO.class))).thenReturn(false);

        assertFalse(channelClientDomain.channelEdit(req));

        verifyNoInteractions(storeApi);
    }

    @Test
    @DisplayName("入参门店名为空时沿用渠道商原门店名")
    void channelEditUsesExistingStoreNameWhenRequestBlank() {
        loginAs(AccountEnum.Client.ADMIN);
        ChannelReq req = request(CommonEnum.YesOrNo.YES, " ");
        ChannelVO current = current(CommonEnum.YesOrNo.NO);
        current.setStoreName("原门店");
        when(channelRepository.channel(CHANNEL_ID)).thenReturn(current);
        when(channelAssembler.req2VO(req)).thenReturn(new ChannelVO());
        when(channelRepository.save(any(ChannelVO.class))).thenReturn(true);

        assertTrue(channelClientDomain.channelEdit(req));

        verify(storeApi).openStore(CHANNEL_ID, null, "原门店", null);
    }

    /**
     * 构造渠道商修改入参
     *
     * @param storePermission 门店权限
     * @param storeName       门店名称
     * @return 渠道商修改入参
     */
    private ChannelReq request(CommonEnum.YesOrNo storePermission, String storeName) {
        ChannelReq req = new ChannelReq();
        req.setId(CHANNEL_ID);
        req.setStorePermission(storePermission);
        req.setStoreName(storeName);
        return req;
    }

    /**
     * 构造修改前渠道商
     *
     * @param storePermission 门店权限
     * @return 渠道商视图
     */
    private ChannelVO current(CommonEnum.YesOrNo storePermission) {
        ChannelVO current = new ChannelVO();
        current.setId(CHANNEL_ID);
        current.setStorePermission(storePermission);
        return current;
    }

    /**
     * 模拟登录端
     *
     * @param client 客户端
     */
    private void loginAs(AccountEnum.Client client) {
        SecurityContextHolder.set(TokenConstants.DETAILS_CLIENT, client.getCode());
    }
}
