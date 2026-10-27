package com.newzkl.platform.base.biz.account.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.model.req.BIOperatorQuery;
import com.newzkl.platform.base.biz.account.model.vo.ChannelMiniFinanceVO;
import com.newzkl.platform.base.common.ddd.model.vo.EditColumnVO;
import com.newzkl.platform.base.biz.account.model.dto.ChannelDTO;
import com.newzkl.platform.base.biz.account.model.req.ChannelCustomSaveReq;
import com.newzkl.platform.base.biz.account.model.req.ChannelQuery;
import com.newzkl.platform.base.biz.account.model.req.ChannelReq;
import com.newzkl.platform.base.biz.account.model.res.ChannelDropdownRes;
import com.newzkl.platform.base.biz.account.model.res.ChannelRes;
import com.newzkl.platform.base.biz.account.model.vo.ChannelVO;

import java.util.List;

/**
 * 渠道商端服务
 *
 * @author fang
 */
public interface ChannelClientDomain {

    Long channelCustomSave(ChannelCustomSaveReq customSaveReq);

    /**
 * 渠道商修改
 *
 * <p>平台端把门店权限由「否」改为「是」时, 同步开通一间数字门店。</p>
 *
 * @param channelReq 渠道商修改请求
 * @return 是否修改成功
 */
    Boolean channelEdit(ChannelReq channelReq);

    int channelDelete(List<Long> channelIdList);

    void channelEdit(List<EditColumnVO> editColumnList, Long id);

    /**
 * 微信绑定回写: 把 openId/unionId 落到 channel 表
 *
 * @param accountId 渠道商账号ID (与 channel 主键同值)
 * @param openId    微信 openId
 * @param unionId   微信 unionId
 * @return 是否回写成功
 */
    boolean bindChannelWx(Long accountId, String openId, String unionId);

    /**
 * 渠道商纯净详情
 *
 * @param channelId 渠道商账号ID
 * @return 只含 channel 自有列的纯净视图
 * @ext 主数据 channel (无副数据)
 */
    ChannelDTO channelBase(Long channelId);

    /**
 * 渠道商详情
 *
 * @param channelId 渠道商账号ID (channel 表主键即账号ID)
 * @return 渠道商聚合视图
 * @ext 主数据 channel / 副数据 account
 */
    ChannelRes channel(Long channelId);

    Page<ChannelVO> channelPageList(ChannelQuery channelQuery);

    ChannelMiniFinanceVO channelMiniFinanceVO(BIOperatorQuery query);

    /**
 * 渠道商筛选下拉
 *
 * @param name 渠道商名称关键字, 可空
 * @return 下拉行列表, 按账号 ID 倒序
 */
    List<ChannelDropdownRes> channelDropdown(String name);
}
