package com.newzkl.platform.base.biz.goods.domain.spu.tag;

import com.newzkl.platform.base.common.ddd.model.tag.GoodsTagContext;
import com.newzkl.platform.base.common.ddd.model.tag.GoodsTagRule;
import com.newzkl.platform.base.common.ddd.model.vo.GoodsTagVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/**
 * 商品标签解析器
 *
 * <p>收集容器内全部 {@link GoodsTagRule} 实现, 按标签优先级统一排序后输出;
 * 插件未装配时对应规则不存在, 该标签自然不输出</p>
 *
 * @author KC
 */
@Slf4j
@Service
public class GoodsTagResolver {

    /**
     * 已注册规则, 按标签优先级升序
     */
    private final List<GoodsTagRule> ruleList;

    public GoodsTagResolver(List<GoodsTagRule> ruleList) {
        this.ruleList = ruleList.stream()
                .sorted(Comparator.comparing(rule -> rule.tag().getPriority()))
                .toList();
    }

    /**
     * 解析商品标签
     *
     * @param context 标签判断上下文
     * @return 按优先级从高到低排序的标签列表, 无命中为空列表
     */
    public List<GoodsTagVO> resolve(GoodsTagContext context) {
        return ruleList.stream()
                .filter(rule -> rule.matches(context))
                .map(rule -> rule.tag().toVO())
                .toList();
    }
}
