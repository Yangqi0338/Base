package com.newzkl.platform.base.biz.account.domain.service.impl;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.repository.PackGoodsRepository;
import com.newzkl.platform.base.biz.account.domain.service.PackGoodsDomain;
import com.newzkl.platform.base.biz.account.model.pack.query.PackGoodsQuery;
import com.newzkl.platform.base.biz.account.model.pack.req.PackGoodsCommand;
import com.newzkl.platform.base.biz.account.model.pack.res.PackGoodsRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 入会礼包商品领域服务实现
 *
 * @author KC
 */
@Slf4j
@Service("packGoodsDomainImpl")
@RequiredArgsConstructor
public class PackGoodsDomainImpl implements PackGoodsDomain {

    private final PackGoodsRepository packGoodsRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long packGoodsSave(PackGoodsCommand command) {
        PackGoodsRes res = TransferUtils.transfer(command, PackGoodsRes::new);
        if (command.getId() == null) {
            if (res.getState() == null) {
                res.setState(CommonEnum.YesOrNo.NO);
            }
            PackGoodsRes saved = packGoodsRepository.save(res);
            log.info("新增入会礼包商品成功，ID：{}", saved.getId());
            return saved.getId();
        }
        ThrowsException.isTrue(packGoodsRepository.getById(command.getId()) == null, BaseErrorCode.NODATA, "入会礼包商品");
        packGoodsRepository.updateById(res);
        log.info("修改入会礼包商品成功，ID：{}", res.getId());
        return res.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void packGoodsDelete(List<Long> idList) {
        ThrowsException.isTrue(idList == null || idList.isEmpty(), BaseErrorCode.PARAM, "删除时ID集合不能为空");
        packGoodsRepository.deleteBatch(idList);
        log.info("删除入会礼包商品成功，ID：{}", idList);
    }

    @Override
    public PackGoodsRes packGoodsVO(Long id) {
        PackGoodsRes res = packGoodsRepository.getById(id);
        ThrowsException.isNull(res, BaseErrorCode.NODATA, "入会礼包商品记录不存在");
        return res;
    }

    @Override
    public Page<PackGoodsRes> packGoodsVOList(PackGoodsQuery query) {
        return packGoodsRepository.pageQuery(query);
    }

    @Override
    public PackGoodsRes findByTypeAndLevel(AccountEnum.Identity type, Integer level) {
        PackGoodsQuery query = new PackGoodsQuery();
        query.setType(type);
        query.setLevel(level);
        query.resetQuerySingle();
        List<PackGoodsRes> records = packGoodsRepository.pageQuery(query).getRecords();
        return records.isEmpty() ? null : records.get(0);
    }
}
