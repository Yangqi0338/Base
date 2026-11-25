package com.newzkl.platform.base.common.ddd.infrastructure.contract;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.DeliverErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.EntitlementErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.FinanceErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.MarketErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.OrderErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.RedemptionCodeErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.RefundErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.StoreErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.SupplierErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 错误码契约测试
 *
 * <p>扫描 classpath 全部 {@link ErrorCode} 实现, 断言 code 全局唯一且落在登记号段;
 * 新增错误码枚举须先在 {@link #CODE_RANGES} 登记号段, 否则测试失败</p>
 */
class ErrorCodeContractTest {

    /**
     * 枚举类 -> 允许号段, 闭区间且互不重叠
     */
    private static final Map<Class<?>, int[][]> CODE_RANGES = new LinkedHashMap<>();

    static {
        CODE_RANGES.put(BaseErrorCode.class, new int[][]{{0, 699}, {998, 999}, {1010, 1010}});
        CODE_RANGES.put(AccountErrorCode.class, new int[][]{{700, 799}, {1000, 1099}});
        CODE_RANGES.put(SpuErrorCode.class, new int[][]{{1100, 1199}});
        CODE_RANGES.put(OrderErrorCode.class, new int[][]{{2000, 2099}});
        CODE_RANGES.put(RefundErrorCode.class, new int[][]{{2200, 2299}});
        CODE_RANGES.put(DeliverErrorCode.class, new int[][]{{2300, 2399}});
        CODE_RANGES.put(FinanceErrorCode.class, new int[][]{{2400, 2499}, {4000, 4099}});
        CODE_RANGES.put(PackageErrorCode.class, new int[][]{{2500, 2599}});
        CODE_RANGES.put(MarketErrorCode.class, new int[][]{{4100, 4199}});
        CODE_RANGES.put(StoreErrorCode.class, new int[][]{{4200, 4299}});
        CODE_RANGES.put(SupplierErrorCode.class, new int[][]{{4700, 4799}});
        CODE_RANGES.put(EntitlementErrorCode.class, new int[][]{{2600, 2699}});
        CODE_RANGES.put(RedemptionCodeErrorCode.class, new int[][]{{2700, 2799}});
    }

    /**
     * 错误码全局唯一且落在登记号段
     */
    @Test
    void errorCodesMustBeGloballyUniqueAndInRange() {
        Set<Class<?>> implementations = scanImplementations();
        assertFalse(implementations.isEmpty(), "未扫描到 ErrorCode 实现");

        Map<Integer, String> owners = new HashMap<>();
        List<String> violations = new ArrayList<>();

        for (Class<?> type : implementations) {
            if (!type.isEnum()) {
                violations.add("ErrorCode 实现必须是枚举: " + type.getName());
                continue;
            }
            int[][] ranges = CODE_RANGES.get(type);
            if (ranges == null) {
                violations.add("未登记号段: " + type.getName());
                continue;
            }
            for (Object constant : type.getEnumConstants()) {
                ErrorCode errorCode = (ErrorCode) constant;
                String owner = type.getSimpleName() + "." + ((Enum<?>) constant).name();
                Integer code = errorCode.getCode();
                if (code == null) {
                    violations.add(owner + " 的 code 为空");
                    continue;
                }
                String previous = owners.putIfAbsent(code, owner);
                if (previous != null) {
                    violations.add(String.format("code %d 重复: %s / %s", code, previous, owner));
                }
                if (!inRange(ranges, code)) {
                    violations.add(String.format("%s(%d) 不在号段 %s", owner, code, rangeText(ranges)));
                }
            }
        }

        for (Class<?> registered : CODE_RANGES.keySet()) {
            if (!implementations.contains(registered)) {
                violations.add("号段已登记但未扫描到实现: " + registered.getName());
            }
        }

        assertTrue(violations.isEmpty(), "错误码契约违规:\n" + String.join("\n", violations));
    }

    /**
     * 扫描 classpath 全部 ErrorCode 实现
     *
     * @return 实现类集合
     */
    private static Set<Class<?>> scanImplementations() {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AssignableTypeFilter(ErrorCode.class));
        return scanner.findCandidateComponents("com.newzkl.platform")
                .stream()
                .map(BeanDefinition::getBeanClassName)
                .map(ErrorCodeContractTest::loadClass)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * 判断 code 是否落在任一允许号段
     *
     * @param ranges 允许号段
     * @param code   错误码
     * @return 落在任一区间返回 true
     */
    private static boolean inRange(int[][] ranges, int code) {
        for (int[] range : ranges) {
            if (code >= range[0] && code <= range[1]) {
                return true;
            }
        }
        return false;
    }

    /**
     * 生成号段可读文本
     *
     * @param ranges 允许号段
     * @return 形如 2400-2499,4000-4099 的文本
     */
    private static String rangeText(int[][] ranges) {
        return Arrays.stream(ranges)
                .map(range -> range[0] + "-" + range[1])
                .collect(Collectors.joining(","));
    }

    /**
     * 按名称加载类, 不触发静态初始化
     *
     * @param className 类名
     * @return 类对象
     */
    private static Class<?> loadClass(String className) {
        try {
            return Class.forName(className, false, ErrorCodeContractTest.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("加载错误码实现失败: " + className, e);
        }
    }
}
