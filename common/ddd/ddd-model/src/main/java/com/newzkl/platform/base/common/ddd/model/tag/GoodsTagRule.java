package com.newzkl.platform.base.common.ddd.model.tag;

import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsTagEnum;

/**
 * 商品标签判断规则
 *
 * <p>一个标签一个实现, 只读取上下文做纯判断, 不发起远程查询;
 * 跨域事实由装配方批量取好后放入 {@link GoodsTagContext}</p>
 *
 * @author KC
 */
public interface GoodsTagRule {

    /**
     * 规则对应的标签
     *
     * @return 标签枚举
     */
    GoodsTagEnum tag();

    /**
     * 是否命中标签
     *
     * @param context 标签判断上下文
     * @return true 命中
     */
    boolean matches(GoodsTagContext context);
}
