package com.newzkl.platform.base.biz.account.facade;

import com.newzkl.platform.base.biz.account.facade.model.AccountIdListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteChainRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.MemberBriefRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.MemberBriefRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.MemberNicknameRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.WxBindRpcReq;
import com.newzkl.platform.base.biz.account.facade.model.WxOpenIdRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import com.newzkl.platform.base.common.ddd.facade.ChannelRegisterReq;
import com.newzkl.platform.base.common.ddd.facade.IdentityRegisterRpcReq;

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
public interface AccountFacade {

    /**
     * 按账号ID批量查账号
     *
     * @param query 查询条件 (所属端 + 账号ID列表)
     * @return 账号列表
     */
    List<AccountGroupVO> listAccountByIds(AccountIdListRpcQuery query);

    /**
     * 按账号列出所属租户的员工账号ID
     *
     * <p>以 mainAccountId 定位租户 (主账号为 0, 员工为主账号ID), 返回该租户下全部员工账号ID,
     * 不含主账号本身。供角色人数等需要按租户收敛的场景使用</p>
     *
     * @param query 查询条件 (所属端 + 租户内任意账号ID)
     * @return 员工账号ID列表
     */
    List<Long> listStaffAccountIds(AccountIdRpcQuery query);

    /**
     * 按昵称查会员账号ID
     *
     * @param query 查询条件 (会员昵称)
     * @return 会员账号ID列表
     */
    List<Long> queryMember(MemberNicknameRpcQuery query);

    /**
     * 获取账号信息
     *
     * @param query 查询条件 (所属端 + 账号ID)
     * @return 账号信息, 不存在返回 null
     */
    AccountGroupVO accountInfo(AccountIdRpcQuery query);

    boolean registerChannel(ChannelRegisterReq req);

    AccountRpcVO accountInfo(AccountRpcQuery query);

    /**
     * 按凭证查全部端账号
     *
     * <p>client 为空时不限端, 同一 username 可能存在多端账号, 全部返回供登录侧按端优先级择主</p>
     *
     * @param query 查询条件 (username | client)
     * @return 账号列表
     */
    List<AccountRpcVO> accountInfoList(AccountRpcQuery query);

    AccountRpcVO register(List<IdentityRegisterRpcReq> registerRpcReq);

    boolean accountEdit(AccountRpcVO rpcVO);

    /**
     * 微信绑定回写: 按身份把 openId/unionId 落到身份表
     *
     * <p>登录场景传 wxCode 换码后调用, 保持小程序登录与自主注册口径一致。
     * 只覆盖 member/channel 两种小程序身份, 其余身份返回 false 不回写。</p>
     *
     * @param req 绑定入参 (身份 + 账号ID + openId + unionId)
     * @return 是否回写成功
     */
    boolean bindWx(WxBindRpcReq req);

    /**
     * 按账号查微信 openId
     *
     * <p>供支付等三方场景回填 openId。member 优先、channel 兜底, 均无则 null。</p>
     *
     * @param query 查询条件 (账号ID + 身份, 身份可空)
     * @return openId, 无则 null
     */
    String queryWxOpenId(WxOpenIdRpcQuery query);

    /**
     * 按账号查会员展示资料
     *
     * <p>供个人主页等跨域渲染场景取昵称/头像/背景图, 只回展示字段</p>
     *
     * @param query 查询条件 (账号ID)
     * @return 会员展示资料, 不存在或非会员身份返回 null
     */
    MemberBriefRpcVO memberBrief(MemberBriefRpcQuery query);

    /**
     * 查询邀请祖先链
     *
     * <p>按被邀请账号ID沿邀请关系向上追溯, 账号ID序列按代际升序; 最大追溯深度空/小于 1 取 4</p>
     *
     * @param query 查询条件 (被邀请账号ID + 最大追溯深度)
     * @return 祖先账号ID序列, 无邀请链返回空列表
     */
    List<Long> inviteChain(InviteChainRpcQuery query);

    /**
     * 获取会员编号，存量会员缺号时补发。
     *
     * @param query 会员账号标识
     * @return 会员编号，未找到有效会员时返回 null
     */
    String ensureMemberNo(AccountIdRpcQuery query);
}
