package com.newzkl.platform.base.biz.content.infrastructure.dao;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.content.infrastructure.entity.MarketingChanmamaCalendarDO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.content.MarketingEnum;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * 蝉妈妈营销日历 DAO
 *
 * @author KC
 */
@Mapper
@Repository
public interface MarketingChanmamaCalendarDAO extends BaseMapper<MarketingChanmamaCalendarDO> {

    /**
     * 构建营销日历列表条件
     *
     * @param start         开始日期
     * @param end           结束日期
     * @param festivalTypes 节点类型
     * @param title         标题关键字
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<MarketingChanmamaCalendarDO> getLw(
            LocalDate start, LocalDate end, List<MarketingEnum.FestivalType> festivalTypes, String title) {
        BaseLambdaQueryWrapper<MarketingChanmamaCalendarDO> wrapper =
                new BaseLambdaQueryWrapper<>(MarketingChanmamaCalendarDO.class);
        wrapper.between(MarketingChanmamaCalendarDO::getDay, start, end);
        wrapper.in(CollUtil.isNotEmpty(festivalTypes),
                MarketingChanmamaCalendarDO::getFestivalType, festivalTypes);
        wrapper.notEmptyLike(MarketingChanmamaCalendarDO::getTitle, title);
        wrapper.orderByAsc(MarketingChanmamaCalendarDO::getDay);
        wrapper.orderByAsc(MarketingChanmamaCalendarDO::getId);
        return wrapper;
    }

    /**
     * 构建节点唯一键条件
     *
     * @param day          开始日期
     * @param festivalType 节点类型
     * @param title        节点标题
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<MarketingChanmamaCalendarDO> getLwByKey(
            LocalDate day, MarketingEnum.FestivalType festivalType, String title) {
        BaseLambdaQueryWrapper<MarketingChanmamaCalendarDO> wrapper =
                new BaseLambdaQueryWrapper<>(MarketingChanmamaCalendarDO.class);
        wrapper.eq(MarketingChanmamaCalendarDO::getDay, day);
        wrapper.eq(MarketingChanmamaCalendarDO::getFestivalType, festivalType);
        wrapper.eq(MarketingChanmamaCalendarDO::getTitle, title);
        return wrapper;
    }
}
