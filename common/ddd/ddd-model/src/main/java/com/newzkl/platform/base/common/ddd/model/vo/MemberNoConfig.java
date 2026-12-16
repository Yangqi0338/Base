package com.newzkl.platform.base.common.ddd.model.vo;

import lombok.Data;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 会员靓号配置。未配置时关闭靓号分配。 */
@Data
public class MemberNoConfig {
    /** 会员号正文的 32 个字符，编码和校验共用，顺序不可变更。 */
    public static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";

    /** 是否启用靓号分配，默认关闭。 */
    private Boolean enabled = false;
    /** 分配靓号的概率，整数百分比，0 表示只发普通号，100 表示总是尝试发靓号。 */
    private Integer probability = 0;
    /** 每种类型最多一条，开启总开关时至少启用一条规则。 */
    private List<Rule> rules = List.of();

    public enum Type {
        /** 全长数字连号，如 23456。 */
        DIGIT_ASCENDING,
        /** 全长相同字符重复，如 88888。 */
        REPEAT,
        /** 全长字母顺子，如 ABCDE。 */
        LETTER_ASCENDING,
        /** 指定尾号，如 88。 */
        SUFFIX,
        /** 指定完整号码正文，如 37PN9。 */
        CUSTOM
    }

    @Data
    public static class Rule {
        /** 规则类型，提交枚举英文名。 */
        private Type type;
        /** 页面展示名称，必填。 */
        private String name;
        /** 是否参与靓号分配。 */
        private Boolean enabled;
        /** 正整数，相对权重越大，被选中的机会越高。 */
        private Integer weight;
        /** SUFFIX 填 1～6 位尾号，CUSTOM 填 5 或 6 位正文，无需额外添加前缀 U。其他类型传空数组。仅允许 2～9 和大写字母（不含 I、O）。 */
        private List<String> values = List.of();
    }

    /**
     * 校验配置，关闭的规则也需符合格式要求。
     *
     * @throws IllegalArgumentException 配置不合法，异常信息可用于表单提示
     */
    public void validate() {
        if (enabled == null || probability == null || probability < 0 || probability > 100 || rules == null) {
            throw new IllegalArgumentException("请填写靓号开关、0～100 的整数概率和规则列表");
        }
        Set<Type> types = EnumSet.noneOf(Type.class);
        boolean active = false;
        for (Rule rule : rules) {
            if (rule == null || rule.type == null || rule.name == null || rule.name.isBlank() || rule.enabled == null) {
                throw new IllegalArgumentException("请填写规则类型、名称和启用状态");
            }
            if (!types.add(rule.type)) {
                throw new IllegalArgumentException("规则类型不能重复：" + rule.type);
            }
            if (rule.weight == null || rule.weight <= 0) {
                throw new IllegalArgumentException(rule.name + "的权重必须为正整数");
            }
            validateValues(rule);
            active |= rule.enabled;
        }
        if (enabled && !active) {
            throw new IllegalArgumentException("开启靓号分配时至少启用一条规则");
        }
    }

    private static void validateValues(Rule rule) {
        boolean suffix = rule.type == Type.SUFFIX;
        boolean specified = suffix || rule.type == Type.CUSTOM;
        if (rule.values == null || specified == rule.values.isEmpty()) {
            throw new IllegalArgumentException(specified ? "请填写尾号或指定号码" : "内置规则的号码列表应为空");
        }
        Set<String> numbers = new HashSet<>();
        for (String value : rule.values) {
            if (value == null || value.length() < (suffix ? 1 : 5) || value.length() > 6
                    || !value.chars().allMatch(c -> ALPHABET.indexOf(c) >= 0)) {
                throw new IllegalArgumentException(rule.name + "的号码格式错误：" + value);
            }
            if (!numbers.add(value)) {
                throw new IllegalArgumentException("号码不能重复：" + value);
            }
        }
        if (suffix && coversAllSuffixes(numbers)) {
            throw new IllegalArgumentException("尾号不能覆盖所有号码，请为普通号保留空间");
        }
    }

    // 从长到短合并同一尾号的全部前缀，避免枚举所有五位或六位号码。
    private static boolean coversAllSuffixes(Set<String> suffixes) {
        for (int length = 6; length > 0; length--) {
            Set<String> parents = new HashSet<>();
            for (String value : suffixes) {
                if (value.length() == length) {
                    parents.add(value.substring(1));
                }
            }
            for (String parent : parents) {
                if (ALPHABET.chars().allMatch(c -> suffixes.contains((char) c + parent))) {
                    suffixes.add(parent);
                }
            }
        }
        return suffixes.contains("");
    }
}
