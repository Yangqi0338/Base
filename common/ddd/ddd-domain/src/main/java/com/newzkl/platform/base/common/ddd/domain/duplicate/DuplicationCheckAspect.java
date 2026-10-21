package com.newzkl.platform.base.common.ddd.domain.duplicate;

import cn.hutool.core.text.StrJoiner;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.spring.SpElParseUtil;
import com.newzkl.platform.base.common.ddd.model.duplicate.DuplicationCheckStore;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.MergedAnnotations;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 重复提交校验切面
 *
 * <p>只兜 controller 之外的标注方法 (service / repository / domain 等), web 写端点
 * (含标注解的) 一律由 {@code DuplicationCheckInterceptor} (ddd-action, servlet 层)
 * 按 {@link DuplicationCheckModel} 处理, 两层 key 模型不同互不干扰。controller 判定按
 * 注解全限定名走 {@link MergedAnnotations}, 避免 ddd-domain 编译期依赖 spring-web。
 * 存储走 {@link DuplicationCheckStore} SPI, 默认实现 = core-redis Redis 原子占位</p>
 *
 * @author 孔祥基
 */
@Aspect
@Component
@RequiredArgsConstructor
public class DuplicationCheckAspect {

    /**
     * web 端点注解全限定名, 按名判定避免编译期依赖 spring-web
     */
    private static final Set<String> WEB_ANNOTATIONS = Set.of(
            "org.springframework.stereotype.Controller",
            "org.springframework.web.bind.annotation.RestController");

    private final DuplicationCheckStore duplicationCheckStore;

    @Around("@annotation(duplicationCheck)")
    public Object around(ProceedingJoinPoint joinPoint, DuplicationCheck duplicationCheck) throws Throwable {
        if (isWebEndpoint(joinPoint.getTarget().getClass())) {
            return joinPoint.proceed();
        }
        DuplicationCheckModel model = DuplicationCheckModel.of(duplicationCheck);
        if (!model.enabled()) {
            return joinPoint.proceed();
        }
        String key = generateKey(joinPoint, duplicationCheck);
        if (!duplicationCheckStore.tryOccupy(key, model.time())) {
            throw new PlatformException(BaseErrorCode.REQ_REPEAT.getCode(), model.message());
        }
        return joinPoint.proceed();
    }

    /**
     * 判定目标类是否 web 端点 (@Controller / @RestController, 含元注解组合)
     *
     * @param targetClass 被代理目标类
     * @return true = web 端点, 交拦截器处理
     */
    private boolean isWebEndpoint(Class<?> targetClass) {
        MergedAnnotations annotations = MergedAnnotations.from(targetClass,
                MergedAnnotations.SearchStrategy.TYPE_HIERARCHY);
        return WEB_ANNOTATIONS.stream().anyMatch(annotations::isPresent);
    }

    /**
     * 生成方法级 key: dupCheck:类名:方法名[:SpEL 结果] (type > 1 时拼 SpEL)
     *
     * @param joinPoint        切点
     * @param duplicationCheck 注解
     * @return 判重 key
     */
    private String generateKey(ProceedingJoinPoint joinPoint, DuplicationCheck duplicationCheck) {
        StrJoiner sb = new StrJoiner(":");
        sb.append(DuplicationCheckModel.KEY_PREFIX);
        sb.append(joinPoint.getTarget().getClass().getName());
        sb.append(joinPoint.getSignature().getName());
        if (duplicationCheck.type() > 1) {
            sb.append(SpElParseUtil.generateKeyBySpEL(duplicationCheck.value(), joinPoint));
        }
        return sb.toString();
    }
}
