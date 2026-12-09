package com.newzkl.platform.base.common.ddd.model.auth;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import com.newzkl.platform.base.common.ddd.model.vo.RequestInfo;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Arrays;
import java.util.List;


/**
 * 权限获取工具类
 *
 * @author ruoyi
 */
public class SecurityUtils {
    /**
     * 判断密码是否相同
     *
     * @param rawPassword     真实密码
     * @param encodedPassword 加密后字符
     * @return 结果
     */
    public static boolean matchesPassword(String rawPassword, String encodedPassword) {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }

    public static Long getAccountId() {
        String s = SecurityContextHolder.get(TokenConstants.DETAILS_ACCOUNT_ID, String.class);
        Long accountId = NumberUtil.parseLong(s, null);
//        ThrowsException.isTrue(accountId == null, BaseErrorCode.USER_NOT_LOGIN, "请先登录");
        return accountId;
    }

    public static Long getAccountIdOrNull() {
        String s = SecurityContextHolder.get(TokenConstants.DETAILS_ACCOUNT_ID, String.class);
        return NumberUtil.parseLong(s, null);
    }

    /**
     * 获取当前租户 ID
     *
     * @return 租户 ID，未设置返回 null
     */
    public static Long getTenantIdOrNull() {
        String s = SecurityContextHolder.get(TokenConstants.DETAILS_TENANT_ID, String.class);
        return NumberUtil.parseLong(s, null);
    }

    public static Long getUpId() {
        String s = SecurityContextHolder.get(TokenConstants.DETAILS_UP_ID, String.class);
        return !StrUtil.isBlankOrUndefined(s) ? NumberUtil.parseLong(s) : 0L;
    }

    public static AccountEnum.Client doGetRequestClient() {
        // 先检查前端有没有指定Client
        String client = SecurityContextHolder.get(TokenConstants.REQUEST_CLIENT, String.class);
        return AccountEnum.Client.getByCode(client);
    }

    /**
     * 当前线程是否处于内部 facade 调用中
     *
     * <p>由 {@code @RpcReference} 代理在跨域调用期间置位(见 ddd-infrastructure 的 RpcReferenceBeanPostProcessor),
     * 代表取数方是平台自身流程 —— 定时任务、MQ 消费、其他业务域, 本就没有"端"的概念</p>
     *
     * @return true=内部 facade 调用
     */
    public static boolean isFacade() {
        return SecurityContextHolder.get(TokenConstants.FACADE, Boolean.class) == Boolean.TRUE;
    }

    public static AccountEnum.Client getRequestClient() {
        // 先检查前端有没有指定Client
        AccountEnum.Client client = doGetRequestClient();
        ThrowsException.isTrue(client == null, AccountErrorCode.NO_CLIENT);
        return client;
    }

    public static AccountEnum.Client getClient() {
        AccountEnum.Client client = getClientOrNull();
        if (client == null && isFacade()) {
            // 内部调用无登录态: 不校验端标识, 回 null 由调用方按"非渠道/非供应商"分支取数
            return null;
        }
        ThrowsException.isTrue(client == null, AccountErrorCode.NO_CLIENT);
        return client;
    }

    /**
     * 宽松获取当前请求客户端
     *
     * <p>先取请求头 client, 再回落 token extra clientList 首值, 均取不到回 null;
     * 供 JSON 序列化等不能因缺端标识而失败的链路使用</p>
     *
     * @return 当前客户端, 无身份上下文时 null
     */
    public static AccountEnum.Client getClientOrNull() {
        // 先检查前端有没有指定Client
        AccountEnum.Client client = doGetRequestClient();
        if (client == null) {
            String clientList = SecurityContextHolder.get(TokenConstants.DETAILS_CLIENT, String.class);
            client = AccountEnum.Client.getByCode(CollUtil.getFirst(StrUtil.split(clientList,',')));
        }
        return client;
    }

    public static String getUsername() {
        String s = SecurityContextHolder.get(TokenConstants.DETAILS_USERNAME, String.class);
        return s;
    }

    public static AccountInfo getInfo() {
        String s = SecurityContextHolder.get(TokenConstants.DETAILS_INFO, String.class);
        return TransferUtils.transfer(s, AccountInfo::new);
    }

    public static AccountEnum.Identity getIdentity() {
        String identity = SecurityContextHolder.get(TokenConstants.DETAILS_IDENTITY, String.class);
        Long identityCode = ArrayUtil.get(StrUtil.splitToLong(identity, ','), 0);
        return AccountEnum.Identity.getByCode(identityCode);
    }

    public static List<AccountEnum.Identity> getIdentityList() {
        String identity = SecurityContextHolder.get(TokenConstants.DETAILS_IDENTITY, String.class);
        if (StrUtil.isBlank(identity)) {
            return CollUtil.newArrayList();
        }
        return Arrays.stream(StrUtil.splitToLong(identity, ','))
                .mapToObj(AccountEnum.Identity::getByCode).toList();
    }

    public static RequestInfo getRequestInfo() {
        return SecurityContextHolder.get(TokenConstants.REQUEST_INFO, RequestInfo.class);
    }
}
