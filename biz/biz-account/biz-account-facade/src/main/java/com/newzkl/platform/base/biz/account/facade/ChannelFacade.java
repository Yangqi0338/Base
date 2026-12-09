package com.newzkl.platform.base.biz.account.facade;

import com.newzkl.platform.base.biz.account.facade.model.ChannelBaseRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.ChannelBaseVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelOutVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelPageRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelRpcQuery;

import java.util.List;

/**
 * 运营商域对外契约 (inbound provider)
 *
 * <p>供其他域 (biz-order / biz-goods 的列表查询) 按运营类型收敛数据可见范围, 避免调用方直连
 * biz-account 内部 domain / model。</p>
 *
 * <p>本接口只使用 JDK 类型作出入参, 物理上不引用 biz-account-model
 * (biz-account-facade 的 pom 未声明该依赖), 与 {@code AuthApi} 同口径。</p>
 *
 * @author KC
 */
public interface ChannelFacade {

    /**
     * 通过后台开户流程创建渠道账号及其渠道资料
     *
     * @param phone 登录手机号
     * @param nickname 渠道账号昵称
     * @return 渠道账号 ID
     */
    Long createChannelAccount(String phone, String nickname);


    List<ChannelOutVO> channelList(ChannelRpcQuery query);


    /**
     * 查渠道商基础信息
     *
     * @param query 查询条件 (渠道商ID)
     * @return 渠道商基础信息
     */
    ChannelBaseVO channelBase(ChannelBaseRpcQuery query);

    /**
     * 分页查询渠道商列表
     *
     * <p>口径对等 {@code AccountController#aggPage} 的 {@code identity=CHANNEL}: 以账号为主体分页
     * (含总条数), 每行再回填渠道商列(名称/状态), 故无身份行时渠道商列为空而非整行缺失。</p>
     *
     * @param query 查询条件: 渠道商账号ID集合 + 名称/账号模糊关键字 + 分页(必填)
     * @return 当前页渠道商 + 总条数
     */
    ChannelPageRpcVO channelPage(ChannelRpcQuery query);
}
