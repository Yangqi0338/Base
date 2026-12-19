# 入口目录

维护本单元已经源码/CodeGraph 确认的 HTTP Controller、消息消费者、定时任务和 RPC/Facade 入口。
（CodeGraph CLI 本机暂缺, 本表暂以源码阅读为准, 后续补 CodeGraph 复核）

| 类型 | 类/处理器 | Endpoint/Topic/Job | 输入 | 身份/权限 | 下游 | 查询日期 |
|---|---|---|---|---|---|---|
| HTTP | BankController | POST /bank/bindBankCard | BankCardBindReq | AccountEnum.Identity.MEMBER (@RoleLimit) | TripartitePurseDomain.bindBankCard → AccountPurseRepository.addAccountTripartitePurse (insert) | 2026-11-26 |
| HTTP | BankController | GET /bank/bankCardList | 无 | AccountEnum.Identity.MEMBER (@RoleLimit) | TripartitePurseDomain.queryBankCardList → AccountPurseRepository.queryAccountTripartitePurseList | 2026-11-26 |
| HTTP | BankController | POST /bank/setDefaultBankCard | BankCardDefaultReq | AccountEnum.Identity.MEMBER (@RoleLimit) | TripartitePurseDomain.setDefaultBankCard (事务) → AccountPurseRepository.clearBankCardDefault + markBankCardDefault | 2026-11-26 |
| HTTP | BankController | GET /bank/{id} | PathVariable id | 无 | BankService.detail | 2026-11-26 (@ApiPending 死接口待删) |
| HTTP | BankController | POST /bank/queryPageList · /bank/queryBranchPageList · /bank/queryList · /bank/queryBranchList | BankQuery | 无 | BankService | 2026-11-26 |
| HTTP | WithdrawController | POST /withdraw/rollOutApply | RollOutApplyReq | 登录身份映射客户类型 | WithdrawServiceImpl.rollOutApply → 会员余额/CCI/CCI币开关校验 → CCI币校验余额并扣减 CCI_COIN 落审核申请（申请不换算） | 2026-12-18 |
| HTTP | WithdrawController | POST /withdraw/rollOutApplyAudit | RollOutApplyAuditReq | 登录身份 | WithdrawServiceImpl.rollOutApplyAudit → 审核拒绝退回；CCI_COIN 通过时 CciIncomeDomain.withdraw 按审核时资金池换算并入 BALANCE，不走汇付 | 2026-12-18 |

禁止使用猜测路径；新增入口后同步 SKILL.md 的端点表。
