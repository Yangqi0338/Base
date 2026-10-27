package com.newzkl.platform.base.biz.account.domain.service;


import com.newzkl.platform.base.biz.account.model.dto.EmpDTO;
import com.newzkl.platform.base.biz.account.model.req.EmpCreateReq;
import com.newzkl.platform.base.biz.account.model.req.EmpSaveCommand;
import com.newzkl.platform.base.biz.account.model.res.EmpRes;

import java.util.List;

/**
 * 平台端 (员工) 领域服务
 *
 * @author fang
 */
public interface AdminClientDomain {

    /**
 * 批量新增员工
 *
 * @param empCreateReqList 员工新增请求列表
 * @param parentAccountId  主账号 ID
 */
    void batchEmpCreate(List<EmpCreateReq> empCreateReqList, Long parentAccountId);

    /**
 * 员工修改
 *
 * @param id      员工账号ID (与 emp 主键同值)
 * @param command 员工修改入参
 * @return 影响行数
 * @ext 主数据 emp / 副数据 account
 */
    int empEdit(Long id, EmpSaveCommand command);

    /**
 * 员工纯净详情
 *
 * @param empId 员工账号ID
 * @return 员工纯净视图
 * @ext 主数据 emp (无副数据)
 */
    EmpDTO empBase(Long empId);

    /**
 * 员工聚合详情
 *
 * @param empId 员工账号ID
 * @return 员工聚合视图
 * @ext 主数据 emp / 副数据 account
 */
    EmpRes empDetail(Long empId);
}
