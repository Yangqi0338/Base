package com.newzkl.platform.base.biz.content.model.res;

import lombok.Data;

import java.io.Serializable;

/**
 * 蝉妈妈营销热度趋势点
 *
 * @author KC
 */
@Data
public class ChanmamaTrendPointRes implements Serializable {

    /**
     * 趋势时间
     * @ext 秒级时间戳
     */
    private Long timestamp;

    /**
     * 相关视频数
     */
    private Long awemeCount;
}
