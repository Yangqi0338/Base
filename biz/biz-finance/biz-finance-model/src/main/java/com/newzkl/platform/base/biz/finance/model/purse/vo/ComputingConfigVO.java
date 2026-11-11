package com.newzkl.platform.base.biz.finance.model.purse.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 算力账户配置
 *
 * <p>字典 {@code DictEnum.Key.COMPUTING_CONFIG} (1012) 的 JSON 结构; 比例只有整数口径,
 * 不支持小数</p>
 *
 * @author KC
 */
@Data
public class ComputingConfigVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 兑换比例: 1 分 = N 算力, 正整数
     */
    private Integer ratio;
}
