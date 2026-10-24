package com.newzkl.platform.base.common.ddd.domain.duplicate;

/**
 * 重复提交校验模型 (注解参数的统一视图)
 *
 * <p>{@code DuplicationCheckAspect} (非 controller 方法) 与 {@code DuplicationCheckInterceptor}
 * (web 写端点) 共用的模型处理: 标注解的方法取注解参数, 未标注的 web 写端点取
 * {@link #DEFAULT} (与 {@link DuplicationCheck} 各属性默认值一致), 两处不得各自硬编码默认值</p>
 *
 * @param enabled 是否开启, false 即放行
 * @param time    占位窗口 (秒)
 * @param message 重复提交提示
 * @param type    校验类型: 1-仅请求地址; 2-请求地址 + 请求参数
 * @author KC
 */
public record DuplicationCheckModel(boolean enabled, long time, String message, int type) {

    /**
     * 判重 key 统一前缀
     */
    public static final String KEY_PREFIX = "dupCheck";

    /**
     * 默认模型, 与 {@link DuplicationCheck} 各属性默认值一致
     */
    public static final DuplicationCheckModel DEFAULT = new DuplicationCheckModel(true, 500, "请勿重复提交", 2);

    /**
     * 从注解解析模型, 无注解返回 {@link #DEFAULT}
     *
     * @param duplicationCheck 注解, 可空
     * @return 校验模型
     */
    public static DuplicationCheckModel of(DuplicationCheck duplicationCheck) {
        if (duplicationCheck == null) {
            return DEFAULT;
        }
        return new DuplicationCheckModel(duplicationCheck.enabled(), duplicationCheck.time(),
                duplicationCheck.message(), duplicationCheck.type());
    }
}
