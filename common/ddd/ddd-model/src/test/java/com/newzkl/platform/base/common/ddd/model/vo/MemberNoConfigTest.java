package com.newzkl.platform.base.common.ddd.model.vo;

import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfig.Rule;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfig.Type;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MemberNoConfigTest {
    private final MemberNoConfig config = new MemberNoConfig();

    @Test
    void defaultsToDisabledAndChecksProbabilityBounds() {
        assertFalse(config.getEnabled());
        config.validate();
        for (Integer value : new Integer[]{null, -1, 101}) {
            config.setProbability(value);
            invalid();
        }
        config.setProbability(0);
        config.validate();
        config.setProbability(100);
        config.validate();
        config.setEnabled(null);
        invalid();
    }

    @Test
    void checksRuleFieldsAndRequiresAnActiveRuleWhenEnabled() {
        config.setEnabled(true);
        invalid();
        Rule rule = rule(Type.REPEAT);
        config.setRules(List.of(rule));
        config.validate();
        rule.setEnabled(false);
        invalid();
        rule.setEnabled(null);
        invalid();
        rule.setEnabled(true);
        rule.setWeight(0);
        invalid();
        rule.setWeight(null);
        invalid();
        rule.setWeight(1);
        rule.setName(" ");
        invalid();
        rule.setName("重复");
        rule.setType(null);
        invalid();
        config.setRules(List.of(rule(Type.REPEAT), rule(Type.REPEAT)));
        invalid();
        config.setRules(null);
        invalid();
    }

    @Test
    void checksSuffixAndCustomBodiesWithoutPrefix() {
        config.setRules(List.of(rule(Type.SUFFIX, "U", "ABCDEF"), rule(Type.CUSTOM, "U88888", "88U88")));
        config.validate();
        for (String value : List.of("", "ABCD0", "ABCD1", "ABCDI", "ABCDO", "abcde", "ABCDEFG")) {
            config.setRules(List.of(rule(Type.SUFFIX, value)));
            invalid();
        }
        config.setRules(List.of(rule(Type.CUSTOM, "8888")));
        invalid();
        config.setRules(List.of(rule(Type.SUFFIX)));
        invalid();
    }

    @Test
    void rejectsFullCoverageEvenWithMixedSuffixLengths() {
        assertEquals("23456789ABCDEFGHJKLMNPQRSTUVWXYZ", MemberNoConfig.ALPHABET);
        List<String> alphabet = List.of(MemberNoConfig.ALPHABET.split(""));
        Rule suffix = rule(Type.SUFFIX);
        config.setRules(List.of(suffix));
        suffix.setValues(alphabet);
        invalid();
        List<String> mixed = new ArrayList<>(alphabet);
        mixed.remove("8");
        alphabet.forEach(c -> mixed.add(c + "8"));
        suffix.setValues(mixed);
        invalid();
        mixed.remove("88");
        config.validate();
    }

    private void invalid() {
        assertThrows(IllegalArgumentException.class, config::validate);
    }

    private Rule rule(Type type, String... values) {
        Rule rule = new Rule();
        rule.setType(type);
        rule.setEnabled(true);
        rule.setName(type.name());
        rule.setWeight(1);
        rule.setValues(List.of(values));
        return rule;
    }
}
