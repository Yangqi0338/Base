package com.newzkl.platform.base.biz.account.facade;

import com.newzkl.platform.base.biz.account.facade.model.AccountIdListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountPhoneRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteChainRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.InviteTeamCountRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteTreeBindRpcReq;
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
     * 按手机号精确查询账号ID
     *
     * <p>端为空时跨端查询，结果去重；供门店列表按手机号筛选归属门店</p>
     *
     * @param query 查询条件 (手机号 + 所属端，端可空)
     * @return 账号ID列表，无匹配返回空集合
     */
    List<Long> queryAccountIdsByPhone(AccountPhoneRpcQuery query);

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
     * 分页查被邀账号
     *
     * <p>按邀请人账号ID拉取其被邀账号明细, secondLevel 为 true 时间推口径 (直邀下级所邀账号, 只算第 2 层),
     * 否则直邀口径, 手机号脱敏后回出参;
     * total 与列表同查询口径, 供我的团队页卡片汇总与明细分页共用。
     * 已注销账号不剔除, 邀请为既成事实</p>
     *
     * @param query 查询条件 (邀请人账号ID + 分页参数 + 直推/间推口径)
     * @return 被邀分页结果, 无邀请记录时 total 为 0 列表为空, 每行带该账号直邀人数
     */
    InviteePageRpcVO inviteePage(InviteePageRpcQuery query);

    /**
     * 绑定邀请关系: 被邀请账号挂到邀请账号下
     *
     * <p>落邀请树闭包表, 含防环校验 (自邀/成环/重复绑定) 与按被邀请人的分布式锁串行;
     * 与既有注册邀请字段写入逻辑完全解耦, 由上游在注册完成后显式调用, 校验不通过抛业务异常不吞错</p>
     *
     * @param req 绑定入参 (被邀请人账号ID + 邀请人账号ID)
     * @return 绑定成功返回 true
     */
    boolean bindInvite(InviteTreeBindRpcReq req);

    /**
     * 查邀请祖先链
     *
     * <p>按被邀请账号ID返回其邀请树祖先链账号ID序列, 按代际深度升序, 第 N 项=第 N 代邀请人;
     * 供分佣按代际取链计算</p>
     *
     * @param query 查询条件 (被邀请人账号ID + 最大追溯深度)
     * @return 祖先账号id序列, 无树返回空集合
     */
    List<Long> inviteChain(InviteChainRpcQuery query);

    /**
     * 查团队人数
     *
     * <p>按邀请树深度区间统计后代账号数量, 区间口径: 直推 (1, 1), 间推 (2, 空), 全团队 (1, 空)</p>
     *
     * @param query 查询条件 (本人账号ID + 深度区间)
     * @return 团队人数, 无团队返回 0
     */
    Long inviteTeamCount(InviteTeamCountRpcQuery query);

    /**
     * 获取会员编号，存量会员缺号时补发。
     *
     * @param query 会员账号标识
     * @return 会员编号，未找到有效会员时返回 null
     */
    String ensureMemberNo(AccountIdRpcQuery query);
}
