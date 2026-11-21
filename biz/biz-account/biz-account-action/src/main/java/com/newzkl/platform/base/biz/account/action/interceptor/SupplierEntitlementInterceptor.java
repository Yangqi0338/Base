package com.newzkl.platform.base.biz.account.action.interceptor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.account.action.config.EntitlementProperties;
import com.newzkl.platform.base.biz.account.domain.service.AccountEntitlementDomain;
import com.newzkl.platform.base.biz.account.domain.service.LevelDomain;
import com.newzkl.platform.base.biz.account.model.entitlement.vo.EntitlementVO;
import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.res.LevelRes;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.action.auth.EntitlementFree;
import com.newzkl.platform.base.common.ddd.action.auth.RequireEntitlement;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.EntitlementErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.EntitlementEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 供应商权益门禁拦截器
 *
 * <p>对已登录供应商默认要求存在生效权益; 放行顺序为方法/类 {@link EntitlementFree}、
 * 配置白名单、{@link RequireEntitlement} 或默认企业服务权益。平台端、其他端、未登录与
 * 内部 facade 调用不进入门禁</p>
 *
 * @author KC
 */
@Slf4j
@RequiredArgsConstructor
public class SupplierEntitlementInterceptor implements HandlerInterceptor {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private final AccountEntitlementDomain accountEntitlementDomain;

    private final LevelDomain levelDomain;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        if (EntitlementProperties.gateMode == EntitlementEnum.GateMode.OFF) {
            return true;
        }
        if (SecurityUtils.isFacade()) {
            return true;
        }
        Long accountId = SecurityUtils.getAccountIdOrNull();
        if (accountId == null) {
            return true;
        }
        AccountEnum.Client client = SecurityUtils.getClientOrNull();
        if (client != AccountEnum.Client.SUPPLIER) {
            return true;
        }
        if (isFree(handlerMethod, request)) {
            return true;
        }
        check(handlerMethod, accountId, client, request.getRequestURI());
        return true;
    }

    /**
     * 判断接口是否放行
     *
     * @param handlerMethod 目标 controller 方法
     * @param request       当前请求
     * @return true=放行
     */
    private boolean isFree(HandlerMethod handlerMethod, HttpServletRequest request) {
        if (handlerMethod.getMethodAnnotation(EntitlementFree.class) != null) {
            return true;
        }
        if (handlerMethod.getMethodAnnotation(RequireEntitlement.class) != null) {
            return false;
        }
        if (handlerMethod.getBeanType().getAnnotation(EntitlementFree.class) != null) {
            return true;
        }
        if (handlerMethod.getBeanType().getAnnotation(RequireEntitlement.class) != null) {
            return false;
        }
        String path = stripContextPath(request);
        return EntitlementProperties.freeUrls.stream()
                .filter(StrUtil::isNotBlank)
                .anyMatch(pattern -> PATH_MATCHER.match(pattern.trim(), path));
    }

    /**
     * 校验权益, 不满足时按运行模式记录或抛出业务异常
     *
     * @param handlerMethod 目标 controller 方法
     * @param accountId     账号ID
     * @param client        当前端
     * @param uri           请求路径
     */
    private void check(HandlerMethod handlerMethod, Long accountId, AccountEnum.Client client, String uri) {
        RequireEntitlement requirement = handlerMethod.getMethodAnnotation(RequireEntitlement.class);
        if (requirement == null) {
            requirement = handlerMethod.getBeanType().getAnnotation(RequireEntitlement.class);
        }
        PrivilegeEnum.PlanType planType = requirement == null
                ? PrivilegeEnum.PlanType.ENTERPRISE_SERVICE : requirement.planType();
        int minLevel = requirement == null ? 0 : requirement.minLevel();
        EntitlementVO entitlement = accountEntitlementDomain.current(accountId, client, planType);
        boolean allowed = entitlement != null
                && (minLevel <= 0 || levelReached(entitlement.getLevelId(), minLevel));
        if (allowed) {
            return;
        }
        String reason = entitlement == null ? "无生效权益" : "等级低于要求";
        if (EntitlementProperties.gateMode == EntitlementEnum.GateMode.LOG) {
            log.warn("供应商权益门禁观察: accountId={}, client={}, planType={}, minLevel={}, uri={}, reason={}",
                    accountId, client, planType, minLevel, uri, reason);
            return;
        }
        if (entitlement == null) {
            throw ThrowsException.<BusinessException>exception(
                    EntitlementErrorCode.ENTITLEMENT_REQUIRED, planType.getValue());
        }
        throw ThrowsException.<BusinessException>exception(EntitlementErrorCode.ENTITLEMENT_LEVEL_INSUFFICIENT);
    }

    /**
     * 判断权益等级是否达到要求
     *
     * @param levelId  权益等级ID
     * @param minLevel 最低等级值
     * @return true=达到要求
     */
    private boolean levelReached(Long levelId, int minLevel) {
        if (levelId == null) {
            return false;
        }
        LevelQuery query = new LevelQuery();
        query.setId(levelId);
        LevelRes level = CollUtil.getFirst(levelDomain.list(query));
        return level != null && level.getValue() != null && level.getValue() >= minLevel;
    }

    /**
     * 去除上下文路径
     *
     * @param request 当前请求
     * @return 用于白名单匹配的路径
     */
    private String stripContextPath(HttpServletRequest request) {
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (StrUtil.isNotBlank(contextPath) && path.startsWith(contextPath)) {
            return path.substring(contextPath.length());
        }
        return path;
    }
}
