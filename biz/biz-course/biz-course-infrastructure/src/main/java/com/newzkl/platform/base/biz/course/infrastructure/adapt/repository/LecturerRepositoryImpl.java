package com.newzkl.platform.base.biz.course.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.LecturerRepository;
import com.newzkl.platform.base.biz.course.infrastructure.dao.LecturerDAO;
import com.newzkl.platform.base.biz.course.infrastructure.entity.LecturerDO;
import com.newzkl.platform.base.biz.course.model.lecturer.query.LecturerQuery;
import com.newzkl.platform.base.biz.course.model.lecturer.req.LecturerReq;
import com.newzkl.platform.base.biz.course.model.lecturer.res.LecturerRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 讲师仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class LecturerRepositoryImpl extends RepositorySupport implements LecturerRepository {

    private final LecturerDAO lecturerDAO;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(LecturerReq req) {
        LecturerDO lecturerDO = TransferUtils.transfer(req, LecturerDO::new);
        lecturerDAO.insertOrUpdate(lecturerDO);
        return lecturerDO.getId();
    }

    @Override
    public LecturerRes detail(Long id, AccountEnum.Identity identity) {
        if (id == null) {
            return null;
        }
        // 走 getLw 附带身份口径, 跨域 ID 传入时返回 null(记录不存在)
        LecturerQuery query = new LecturerQuery();
        query.setIdList(List.of(id));
        query.setIdentity(identity);
        return TransferUtils.transfer(getOne(lecturerDAO, lecturerDAO.getLw(query)), LecturerRes::new);
    }

    @Override
    public Page<LecturerRes> pageList(LecturerQuery query) {
        Page<LecturerDO> page = lecturerDAO.selectPage(RepositorySupport.page(query),
                lecturerDAO.getLw(query));
        return TransferUtils.transferPage(page, LecturerRes::new);
    }

    @Override
    public List<LecturerRes> listAllEnabled(AccountEnum.Identity identity) {
        LecturerQuery query = new LecturerQuery();
        query.setIsEnabled(CommonEnum.YesOrNo.YES);
        query.setIdentity(identity);
        return TransferUtils.transfers(lecturerDAO.selectList(lecturerDAO.getLw(query)), LecturerRes::new);
    }

    @Override
    public List<Long> idListByIsTop(CommonEnum.YesOrNo isTop) {
        LecturerQuery query = new LecturerQuery();
        query.setIsTop(isTop);
        return listOneField(lecturerDAO, lecturerDAO.getLw(query), LecturerDO::getId);
    }

    @Override
    public LecturerRes getByMainAccountId(Long mainAccountId) {
        if (mainAccountId == null) {
            return null;
        }
        LecturerQuery query = new LecturerQuery();
        query.setMainAccountId(mainAccountId);
        return TransferUtils.transfer(getOne(lecturerDAO, lecturerDAO.getLw(query)), LecturerRes::new);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateEnabled(Long id, CommonEnum.YesOrNo isEnabled) {
        LecturerDO lecturerDO = new LecturerDO();
        lecturerDO.setId(id);
        lecturerDO.setIsEnabled(isEnabled);
        return lecturerDAO.updateById(lecturerDO) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateCategoryName(Long id, String lecturerCategoryName) {
        LecturerDO lecturerDO = new LecturerDO();
        lecturerDO.setId(id);
        lecturerDO.setLecturerCategoryName(lecturerCategoryName);
        return lecturerDAO.updateById(lecturerDO) > 0;
    }

    @Override
    public boolean existsByMainAccountId(Long mainAccountId, Long excludeId) {
        if (mainAccountId == null) {
            return false;
        }
        LecturerQuery query = new LecturerQuery();
        query.setMainAccountId(mainAccountId);
        query.setNotId(excludeId);
        return lecturerDAO.selectCount(lecturerDAO.getLw(query)) > 0;
    }

    @Override
    public long countByCategoryId(Long lecturerCategoryId) {
        if (lecturerCategoryId == null) {
            return 0;
        }
        return lecturerDAO.countByCategoryId(lecturerCategoryId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addFollowCount(Long id, int delta) {
        return lecturerDAO.addFollowCount(id, delta) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(List<Long> idList) {
        return lecturerDAO.deleteByIds(idList) > 0;
    }
}
