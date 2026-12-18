# FindBugs — 全局待复现问题台账

## 状态

- 待复现：尚未稳定复现，需补充最小场景或运行日志
- 待解决：已确认问题，尚未完成修复
- 已完成：已修复并完成验证

## 问题记录

### FB-001：内部类入参的 QDox Javadoc 动态解析失败

- 状态：待复现
- 现象：GlobalExceptionHandler 动态处理校验异常时，部分内部类入参无法读取字段 Javadoc，错误信息缺少字段主体
- 初步线索：运行时类名可能包含 `$`，CommonUtil.loadJavaSource 按内部类名查找 `Outer$Inner.java`，实际源码文件为 `Outer.java`
- 影响范围：MethodArgumentNotValidException、BindException、ConstraintViolationException 的字段文案拼接
- 待补证据：真实请求类、异常类型、targetClass、fieldName、QDox 解析失败日志
- 处理原则：复现前不修改 CommonUtil 内部类源码定位逻辑

### FB-002：算力/链账户出参未按 JavaDoc 清空 amount（3 测试存量红）

- 状态：待解决
- 现象：AccountPurseDomainImplComputingNumTest / AccountPurseDomainImplComputingRecordDisplayTest / AccountPurseDomainImplBlockChainRecordDisplayTest 断言 `assertNull(amount)` 失败（出参仍带金额）
- 根因：`fillComputingNum` / `fillRecordDisplay` 的 COMPUTING/BLOCK_CHAIN 分支只回填整型/次数，未按 JavaDoc 声明清空 amount，实现与注释不符
- 发现渠道：slug23 plans/02 跑 biz-finance-domain 全量测试（2026-11-25），与本任务改动无关（涉及文件未动）
- 处理原则：修复时按 JavaDoc 口径补 `setAmount(null)`（算力/上链次数 1 分 = 1 个，金额列不外露）

### FB-003：ErrorCode 契约测试未登记号段（存量红）

- 状态：已完成
- 现象：ddd-infrastructure `ErrorCodeContractTest.errorCodesMustBeGloballyUniqueAndInRange` 报「未登记号段：EntitlementErrorCode、RedemptionCodeErrorCode」
- 根因：新增 ErrorCode 类未登记进号段清单
- 发现渠道：同 FB-002（2026-11-25 全量测试），与本任务改动无关
- 修复记录：slug23 plans/03 期间登记 EntitlementErrorCode(2600-2699) / RedemptionCodeErrorCode(2700-2799) 后转绿（2026-11-25）

### FB-004：biz-market 存量测试与主代码签名/SQL 漂移（存量红）- 状态：待解决
- 现象：
  - `MarketRelationDAOSupplierScopeTest` 3 失败 + 1 错误：排序 SQL 断言期望 `sp.supply_price asc` 等列前缀写法，实际 mapper 生成 `supplier_price asc`/`unknown_column asc`；`categoryQueryScopesAndDeduplicatesAcrossSupplierMarkets` 传参缺 `marketIdList` 触发 OGNL 空值
  - 主代码演进（`GoodsRelationRepository.marketGoodsCategories` 改批量入参、`SupplierMarketGoodsQuery` 供货价改 `Money[] supplyPrice` 区间、`BizPageQuery.accountIdList` 取代 Security 取数、`MarketRelationServiceImpl` 增加 SupplierApi 依赖）后测试未同步
- 发现渠道：slug23 plans/03 跑 biz-market-application/infrastructure 全量测试（2026-11-25），与本任务改动无关
- 修复记录：随 plans/03 已顺手修四处（MarketGoodsServiceImplTest 分类/NPE 两用例、MarketRelationServiceImplTest 补 SupplierApi、DAO 测试 supplyPrice setter）——仅改签名适配，SQL 断言漂移未动
- 处理原则：需对照 mapper 现行排序/去重语义重写断言，独立任务处理

### FB-005：queryAccountPurse 赠送额度未按 JavaDoc 限定科目（已修复）

- 状态：已完成
- 现象：AccountPurseRepositoryImplTest.shouldExposeGiftAmountFromGiftDetails 断言 MARKETING 科目 giftAmount 为 null 失败（实际返回汇总值）
- 根因：fillGiftAmount 对所有科目无条件汇总 GIFT 明细并 set（无 GIFT 时也 set ZERO），与 JavaDoc「仅商品位/算力/上链次数科目返回」不符
- 发现渠道：slug23 plans/07 跑 biz-finance-infrastructure 全量测试（2026-11-25），与本任务改动无关（涉及方法未动）
- 修复记录：fillGiftAmount 补 `isHasTerm()` 前置判断（GOODS_SEAT/BLOCK_CHAIN/COMPUTING 三科目才有赠送额度概念），非限期科目不外露 giftAmount，转绿（2026-11-25）

### FB-006：汇付开户影像契约测试 Hutool 序列化断言红（存量红）

- 状态：待解决
- 现象：biz-finance-application HuiFuThirdPartyPurseExtContractTest.commitInfo_hutoolKeepsNestedObject 报 `stored.getJSONObject("purseExt")` 返回 null（Hutool 序列化后顶层无 purseExt 嵌套对象）
- 根因：待复现定位——HuiFuEntUserApplyAccountReq 的 purseExt 属性在 Hutool toJsonStr 下未按预期嵌套（疑 @JsonProperty 命名/可见性与 Hutool 反射口径不一致）
- 发现渠道：slug23 plans/07 首次跑 biz-finance-application 全量测试（2026-11-25），与本任务改动无关（测试为存量已提交文件）
- 处理原则：需确认「commit_info 走 Hutool 序列化」的真实存储键形态后修断言或修序列化口径，独立任务处理；期间全量跑 biz-finance-application 用 `-Dtest=!HuiFuThirdPartyPurseExtContractTest` 绕过

### FB-007：biz-content 存量测试与主代码签名漂移（存量红）

- 状态：待解决
- 现象：biz-content-infrastructure test-compile 失败——`VideoDomainLifecycleTest` 构造 VideoDomainImpl 少参（缺 MessageApi）、MaterialDTO/MaterialRelationDTO 找不到 builder()；`MaterialSpuVideoAppendTest` copyOrCreateVideo 入参签名漂移（需 Long/BizType/Long/String）
- 根因：主代码演进（VideoDomainImpl 增 MessageApi 依赖、copyOrCreateVideo 签名变更、DTO Builder 配置）后存量测试未同步
- 发现渠道：slug23 plans/09 Base 全仓 clean install（2026-11-25），与本任务改动无关（biz-content 另有 AI 视频链路在途改动）
- 处理原则：独立任务对齐签名重写断言；期间 Base 全仓 install 用 `-Dmaven.test.skip=true` 跳测试编译绕过

### FB-008：StoreGoodsDomainImplDistributionVideoTest.updateAggPropagatesOfflineVideoFailure 存量红

- 状态：待解决
- 现象：断言 `isSameAs(视频不存在异常)` 失败，实际抛出「商品供应商记录不存在」
- 根因：updateAgg 营销视频链路在 `contentApi.offlineGoodsVideo` 之前新增了 `spu.getAccountId()` 判空守卫（`ThrowsException.isTrue(spu == null || spu.getAccountId() == null, ...)`），测试未 stub `goodsApi.spu` 且 fixture 无 accountId，守卫先于视频下架抛出
- 发现渠道：铺货列表供应商过滤任务跑 biz-store-domain 全量测试（2026-11-25），经 git stash 干净工作区复跑确认与本任务改动无关
- 处理原则：独立任务补 stub（`goodsApi.spu(SPU_ID)` 返回带 accountId 的 SPU）或调整断言顺序；期间跑 biz-store-domain 全量用 `-Dtest=!StoreGoodsDomainImplDistributionVideoTest` 绕过

### FB-009：ChannelIdentityPolicyMarketSupplierTest 3 失败（存量红）

- 状态：待解决
- 现象：
  - `nonSupplierAccountStopsRegistration` / `missingMarketSupplierStopsRegistration`：期望抛 BusinessException 实际未抛
  - `validMarketSupplierIsCheckedBeforeChannelInitialization`：`accountRepository.account` 期望 20L 实际收到 100L（`ChannelIdentityPolicy.resolveChannelName` 用了 accountId 而非 marketSupplierId）
- 根因：`ChannelIdentityPolicy` 市场供应商校验语义演进后测试未同步（提交 96d5e42fd「修正」附近），语义与测试预期漂移
- 发现渠道：slug30 团队直邀查询跑 biz-account-application 全量测试（2026-11-26），与本任务改动无关（本次仅新增 inviteePage 查询链路）
- 处理原则：独立任务对照现行注册策略语义重写断言；期间 biz-account-application 全量用 `-Dtest=!ChannelIdentityPolicyMarketSupplierTest` 绕过

### FB-010：AccountDAOSimplePageQueryTest identity 断言与 getLw 现行语义漂移（存量红）

- 状态：待解决
- 现象：`AccountDAOSimplePageQueryTest.simplePageFiltersByNicknameIdentityAccountAndClient` 断言 identity_list 走 `find_in_set` 失败，实际 getLw 生成 `identity_list = #{...}`（`notEmptyEq`）
- 根因：getLw identity 条件语义演进（in→eq 或反之）后测试未同步
- 发现渠道：slug38 直推/间推改造跑 biz-account-infrastructure 全量测试（2026-11-26），与本任务改动无关（该用例未触发新增的 secondLevel inSql 分支，失败 SQL 无该片段）
- 处理原则：独立任务对照现行 identity 条件语义重写断言；期间 biz-account-infrastructure 全量用 `-Dtest=!AccountDAOSimplePageQueryTest` 绕过

### FB-011：SimpleAccountPageDomainTest 6 失败（存量红）

- 状态：待解决
- 现象：
  - `rejectsMissingClient`：期望 NO_CLIENT(1008) 实际 602（BaseErrorCode.PARAM，AccountDomainImpl.simpleAccountPage 现行抛「身份不能为空」走 PARAM）
  - `otherClientRejectsMissingAccountId`：期望 611 实际 602（同上 PARAM 口径）
  - `otherClientsOnlyQueryOwnAccountAndClient`[4]：期望命中 [1001] 实际 [9999]（simpleAccountPage 查询条件语义与测试期望漂移）
- 根因：simpleAccountPage 校验码与查询条件语义演进后测试未同步
- 发现渠道：slug42 邀请树 plans/01 跑 biz-account-domain 全量测试（2026-11-26），经 `git stash -u` 干净工作区复跑确认与本次改动无关（stash 后仍 6 失败）
- 处理原则：独立任务对照现行 simpleAccountPage 语义重写断言；期间 biz-account-domain 全量用 `-Dtest=!SimpleAccountPageDomainTest` 绕过

### FB-012：SimpleAccountPageControllerTest standaloneSetup 传字面 null（存量红）

- 状态：待解决
- 现象：`simplePageBindsNicknameAndReturnsAccountSummary` 报 NPE `Cannot invoke "Object.getClass()" because "bean" is null`（SimpleAccountPageControllerTest:46，`standaloneSetup(null, new AccountController(null, null, null))` 第一个 bean 字面传 null）；且 `@Mock accountDomain` 未装配进 controller（构造全 null），verify 断言即使 MockMvc 跑通也不会命中 mock
- 根因：测试写法残缺（standaloneSetup 不接受 null bean；mock 未注入被测对象），疑为生成/改写时遗留
- 发现渠道：slug42 邀请树 plans/02 跑 biz-account-action 全量测试（2026-11-26）；文件已提交且本次工作区未改动（git status 确认仅新增 InviteTreeBindCmd/InviteTreeController 两个文件），与本改动无关
- 处理原则：独立任务修复——`standaloneSetup(new AccountController(accountDomain, null, null))` 注入 mock 并核对 AccountController 现行构造签名；期间 biz-account-action 全量用 `-Dtest=!SimpleAccountPageControllerTest` 绕过

### FB-013：account 邀请三字段写入链 4 缺陷（BUG-1 已随 slug42 plans/07 修复，BUG-2/3/4 用户签死不修存档）

- 状态：待解决（用户决策 2026-11-26：S3「一行都不碰」，由独立邀请树 invite_tree 承接增量，不在本仓修；**2026-11-26 晚二次修订**：用户令树绑定织入注册链路并删独立 controller，随织入必须修复 BUG-1 否则邀请码注册不通——见 slug42 plans/07）
- 现象（排查结论存档，详见 `D:\workspace\planning\42-invite-tree-commission\findings.md`）：
  - BUG-1：邀请链写入 NPE——commit 8979326f6 把 `!isRegisterOnce` 误改为 `isRegisterOnce`（且 isTrue 误作 isFalse，双重反相），带邀请码注册任何路径均不通（首次 NPE / 注销复用抛 PARAM_YQM）。**已修复 2026-11-26**：`AccountLoginServiceImpl.doRegister` 守卫还原 `isTrue(!isRegisterOnce && existAccount.getInviteAccountId() != null, PARAM_YQM)`，修复动机与证据见 plans/07
  - BUG-2：跨端邀请不写链（仅同端 invite 落 pid_list）——不修
  - BUG-3：脏链传播——上游 pid_list 为 `null,`/`自身id,` 字面脏段时 concat 原样扩散（与『null,'『自身id,' 实库脏数据吻合）——不修
  - BUG-4：重复注册时 pid=self 覆盖——不修
- 影响：CCI 邀请分佣自 2026-11-26 起从 `invite_tree` 实时树取链（plans/04）；树增量随邀请码注册自动织入（plans/07），存量账号无树
- 后果备注：存量账号无树 → 分佣仅 generation 0、团队统计 0、明细空页（S2 已签口径）

### FB-014：biz-ai-domain 三个测试类 AiImageDrawRequest 构造器签名过期

- 状态：待解决
- 现象：`AiImageDesignDomainTest` / `AiImageDomainBatchTest` / `ImageDesignSceneStrategyTest` 按旧参数个数调 AiImageDrawRequest 构造器，testCompile «找不到合适的构造器»（2026-12-15 验证为存量失败，与证书/订单节点改动无关）
- 影响范围：biz-ai-domain 单测编译；主代码不受影响
- 待补证据：AiImageDrawRequest 字段演进历史（疑加字段后测试夹具未同步）
