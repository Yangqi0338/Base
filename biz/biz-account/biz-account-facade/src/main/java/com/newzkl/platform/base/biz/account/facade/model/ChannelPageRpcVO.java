package com.newzkl.platform.base.biz.account.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 渠道商分页出参
 *
 * <p>本模块契约只用 JDK 类型 (不引 mybatis-plus), 故分页以 {@code total + records} 自描述,
 * 由调用方装配自己的分页对象。</p>
 *
 * @author KC
 */
@Data
public class ChannelPageRpcVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 符合条件的总条数
     */
    private long total;

    /**
     * 当前页渠道商
     */
    private List<ChannelOutVO> records;

}
