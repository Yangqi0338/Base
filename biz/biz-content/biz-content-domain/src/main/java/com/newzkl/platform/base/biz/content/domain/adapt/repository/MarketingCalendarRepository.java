package com.newzkl.platform.base.biz.content.domain.adapt.repository;

import com.newzkl.platform.base.biz.content.model.dto.MarketingChanmamaCalendarDTO;
import com.newzkl.platform.base.common.ddd.model.enums.content.MarketingEnum;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * 营销日历仓储
 *
 * @author KC
 */
public interface MarketingCalendarRepository {

    /**
     * 查询营销日历列表
     *
     * @param start         开始日期
     * @param end           结束日期
     * @param festivalTypes 节点类型
     * @param title         标题关键字
     * @return 日历列表, 永不为 null
     */
    List<MarketingChanmamaCalendarDTO> list(LocalDate start, LocalDate end,
                                            List<MarketingEnum.FestivalType> festivalTypes, String title);

    /**
     * 按唯一键查询节点
     *
     * @param day          开始日期
     * @param festivalType 节点类型
     * @param title        节点标题
     * @return 节点, 未命中返回 null
     */
    MarketingChanmamaCalendarDTO findByKey(LocalDate day, MarketingEnum.FestivalType festivalType, String title);

    /**
     * 新增节点
     *
     * @param dto 节点数据
     */
    void insert(MarketingChanmamaCalendarDTO dto);

    /**
     * 更新节点
     *
     * @param dto 节点数据
     */
    void update(MarketingChanmamaCalendarDTO dto);

    /**
     * 读取账号关注的节点类型
     *
     * @param accountId 账号 ID
     * @return 关注集合, 永不为 null
     */
    Set<MarketingEnum.FestivalType> getFestivalTypes(Long accountId);

    /**
     * 覆盖账号关注的节点类型
     *
     * @param accountId     账号 ID
     * @param festivalTypes 节点类型集合
     */
    void replaceFestivalTypes(Long accountId, Collection<MarketingEnum.FestivalType> festivalTypes);
}
