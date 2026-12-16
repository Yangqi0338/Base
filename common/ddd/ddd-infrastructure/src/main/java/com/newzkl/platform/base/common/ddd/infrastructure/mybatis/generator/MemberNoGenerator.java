package com.newzkl.platform.base.common.ddd.infrastructure.mybatis.generator;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.dao.IdGeneratorMapper;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfig;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfig.Rule;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfig.Type;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfigSource;
import com.newzkl.platform.base.common.ddd.model.vo.MemberNoStock;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

import static com.newzkl.platform.base.common.ddd.model.vo.MemberNoConfig.ALPHABET;

/** 单实例会员号生成器。先抽取靓号资格，再对有库存的规则按权重抽签。 */
final class MemberNoGenerator extends SegmentIdGenerator {
    private static final long FIVE_DIGIT_LIMIT = 23_488_103L;
    private final Map<Type, ArrayDeque<String>> pools = new EnumMap<>(Type.class);
    private List<Rule> rules = List.of();
    private int probability;
    private int width;
    private MemberNoStock stock;
    private Supplier<MemberNoConfigSource> source;
    private Supplier<MemberNoStock> stocks;
    private int poolSize;
    private boolean initialized;

    MemberNoGenerator(IdGeneratorMapper mapper, PlatformTransactionManager manager, int step) {
        super(mapper, manager, BusinessType.MEMBER_NO, step);
    }

    void configure(Supplier<MemberNoConfigSource> source, Supplier<MemberNoStock> stocks, int poolSize) {
        if (poolSize <= 0 || poolSize > 10000) {
            throw new IllegalArgumentException("每类靓号预取数量应在 1 到 10000 之间");
        }
        this.source = source;
        this.stocks = stocks;
        this.poolSize = poolSize;
    }

    @Override
    long limit() {
        return FIVE_DIGIT_LIMIT + (1L << 30);
    }

    void refreshDictionary() {
        MemberNoConfigSource provider = source == null ? null : source.get();
        if (provider != null) {
            refreshRules(provider.load(), stocks.get(), poolSize);
        }
    }

    synchronized void refreshRules(MemberNoConfig config, MemberNoStock inventory, int size) {
        config.validate();
        List<Rule> enabled = config.getEnabled() ? config.getRules().stream().filter(Rule::getEnabled).toList() : List.of();
        int digits = nextSequence() <= FIVE_DIGIT_LIMIT ? 5 : 6;
        if (!rules.equals(enabled) || digits != width) {
            pools.clear();
            width = digits;
            rules = enabled;
        }
        stock = inventory;
        probability = config.getEnabled() ? config.getProbability() : 0;
        initialized = true;
        if (probability == 0 || stock == null) {
            return;
        }
        for (Rule rule : rules) {
            ArrayDeque<String> pool = pools.computeIfAbsent(rule.getType(), ignored -> new ArrayDeque<>());
            int missing = size - pool.size();
            if (missing <= 0) {
                continue;
            }
            List<String> candidates = candidates(rule, digits, missing);
            Collections.shuffle(candidates);
            List<String> selected = candidates.stream().filter(body -> owner(body) == rule.getType())
                    .map(body -> "U" + body).filter(no -> !pool.contains(no)).toList();
            if (!selected.isEmpty()) {
                pool.addAll(stock.available(selected).stream().limit(missing).toList());
            }
        }
    }

    @Override
    public synchronized String nextUUID(Object... entity) {
        if (!initialized && source != null) {
            refreshDictionary();
        }
        if (probability > 0 && (nextSequence() <= FIVE_DIGIT_LIMIT ? 5 : 6) == width
                && ThreadLocalRandom.current().nextInt(100) < probability) {
            String number;
            while ((number = takePretty()) != null) {
                if (!stock.tryTake(number)) {
                    continue;
                }
                return number.substring(1);
            }
        }
        for (int attempt = 0; attempt < 1000; attempt++) {
            String body = encode(nextId(null));
            if (owner(body) == null && (stock == null || stock.tryTake("U" + body))) {
                return body;
            }
        }
        throw new PlatformException(BaseErrorCode.CUSTOM, "普通会员号连续被靓号规则排除，请检查配置");
    }

    private String takePretty() {
        long total = 0;
        for (Rule rule : rules) {
            var pool = pools.get(rule.getType());
            if (pool != null && !pool.isEmpty()) {
                total += rule.getWeight();
            }
        }
        if (total == 0) {
            return null;
        }
        long draw = ThreadLocalRandom.current().nextLong(total);
        for (Rule rule : rules) {
            var pool = pools.get(rule.getType());
            if (pool != null && !pool.isEmpty() && (draw -= rule.getWeight()) < 0) {
                return pool.removeFirst();
            }
        }
        return null;
    }

    /** 指定号码优先于尾号，尾号优先于内置规则。 */
    private Type owner(String body) {
        Type match = null;
        for (Rule rule : rules) {
            switch (rule.getType()) {
                case CUSTOM -> {
                    if (rule.getValues().contains(body)) {
                        return Type.CUSTOM;
                    }
                }
                case SUFFIX -> {
                    if (rule.getValues().stream().anyMatch(body::endsWith)) {
                        match = Type.SUFFIX;
                    }
                }
                default -> {
                    if (match == null && builtin(rule.getType(), body)) {
                        match = rule.getType();
                    }
                }
            }
        }
        return match;
    }

    private boolean builtin(Type type, String body) {
        char first = body.charAt(0);
        if (type != Type.REPEAT && Character.isDigit(first) != (type == Type.DIGIT_ASCENDING)) {
            return false;
        }
        for (int i = 1; i < body.length(); i++) {
            if (body.charAt(i) != first + (type == Type.REPEAT ? 0 : i)) {
                return false;
            }
        }
        return true;
    }

    private List<String> candidates(Rule rule, int digits, int size) {
        Set<String> numbers = new LinkedHashSet<>();
        switch (rule.getType()) {
            case CUSTOM -> rule.getValues().stream().filter(s -> s.length() == digits).forEach(numbers::add);
            case SUFFIX -> {
                for (String suffix : rule.getValues()) {
                    if (suffix.length() == digits) {
                        numbers.add(suffix);
                    }
                }
                var tails = rule.getValues().stream().filter(s -> s.length() < digits).toList();
                for (int i = 0; !tails.isEmpty() && i < size * 3; i++) {
                    var random = ThreadLocalRandom.current();
                    String suffix = tails.get(random.nextInt(tails.size()));
                    StringBuilder builder = new StringBuilder();
                    while (builder.length() + suffix.length() < digits) {
                        builder.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
                    }
                    numbers.add(builder.append(suffix).toString());
                }
            }
            default -> {
                for (int i = 0; i < ALPHABET.length(); i++) {
                    String body = rule.getType() == Type.REPEAT ? ALPHABET.substring(i, i + 1).repeat(digits)
                            : ALPHABET.substring(i, Math.min(i + digits, ALPHABET.length()));
                    if (body.length() == digits && builtin(rule.getType(), body)) {
                        numbers.add(body);
                    }
                }
            }
        }
        return new ArrayList<>(numbers);
    }

    private String encode(long sequence) {
        boolean fiveDigits = sequence <= FIVE_DIGIT_LIMIT;
        long index = sequence - 1 - (fiveDigits ? 0 : FIVE_DIGIT_LIMIT);
        // 奇数乘子在模 32^n 下可逆。字符表和打散参数上线后不可更改，否则可能与历史号码冲突。
        long mixed = index * 2_654_435_761L + 1_234_567L;
        char[] code = new char[fiveDigits ? 5 : 6];
        for (int i = code.length - 1; i >= 0; i--) {
            code[i] = ALPHABET.charAt((int) (mixed & 31));
            mixed >>>= 5;
        }
        return new String(code);
    }
}
