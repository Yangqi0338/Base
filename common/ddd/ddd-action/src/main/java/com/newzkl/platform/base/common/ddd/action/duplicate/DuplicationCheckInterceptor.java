package com.newzkl.platform.base.common.ddd.action.duplicate;

import cn.hutool.core.text.StrJoiner;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.domain.duplicate.DuplicationCheck;
import com.newzkl.platform.base.common.ddd.domain.duplicate.DuplicationCheckModel;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.duplicate.DuplicationCheckStore;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

/**
 * 重复提交全局拦截器
 *
 * <p>web 写请求 (POST/PUT/DELETE/PATCH) 全局拦截, 模型处理与
 * {@code DuplicationCheckAspect} 同一套 ({@link DuplicationCheckModel}): 方法标
 * {@link DuplicationCheck} 取注解参数模型 ({@code enabled=false} 即放行), 未标注取
 * {@link DuplicationCheckModel#DEFAULT}。key = dupCheck:登录账号:HTTP方法:URI
 * [:queryString 散列:报文散列] (type > 1 才拼参数维度; 报文经
 * {@link DuplicationCheckBodyCacheFilter} 缓存, 未缓存退化为 URI + queryString)。
 * 存储走 {@link DuplicationCheckStore} SPI 原子占位。GET 等读请求不拦。servlet 层实现,
 * 不经 AOP 代理, 开销仅为一次 Redis 往返; 非 controller 的标注方法 (service / repository
 * 等) 由 {@code DuplicationCheckAspect} 兜底</p>
 *
 * @author KC
 */
@RequiredArgsConstructor
public class DuplicationCheckInterceptor implements HandlerInterceptor {

    /**
     * 拦截的写方法, 读方法 (GET/HEAD/OPTIONS) 不拦
     */
    private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "DELETE", "PATCH");

    private final DuplicationCheckStore duplicationCheckStore;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)
                || !WRITE_METHODS.contains(request.getMethod())) {
            return true;
        }
        DuplicationCheckModel model = DuplicationCheckModel.of(
                handlerMethod.getMethodAnnotation(DuplicationCheck.class));
        if (!model.enabled()) {
            return true;
        }
        String key = generateKey(request, model);
        if (!duplicationCheckStore.tryOccupy(key, model.time())) {
            throw new PlatformException(BaseErrorCode.REQ_REPEAT.getCode(), model.message());
        }
        return true;
    }

    /**
     * 生成 web 端点 key: dupCheck:登录账号:HTTP方法:URI[:queryString 散列:报文散列],
     * 参数维度仅 type > 1 时拼入
     *
     * @param request 当前请求
     * @param model   校验模型
     * @return 判重 key
     */
    private String generateKey(HttpServletRequest request, DuplicationCheckModel model) {
        StrJoiner sb = new StrJoiner(":");
        sb.append(DuplicationCheckModel.KEY_PREFIX);
        Long accountId = SecurityUtils.getAccountId();
        if (accountId != null) {
            sb.append(String.valueOf(accountId));
        }
        sb.append(request.getMethod());
        sb.append(request.getRequestURI());
        if (model.type() > 1) {
            if (StrUtil.isNotBlank(request.getQueryString())) {
                sb.append(DigestUtil.md5Hex(request.getQueryString()));
            }
            if (request instanceof CachedBodyRequestWrapper cached && cached.getCachedBody().length > 0) {
                sb.append(DigestUtil.md5Hex(cached.getCachedBody()));
            }
        }
        return sb.toString();
    }
}
