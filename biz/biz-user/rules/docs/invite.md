# biz-user 邀请能力

## 已确认链路

- 邀请码:`TenantController.qrcode`(GET /user/invite/qrcode, 入参 inviteCode + imUserId) -> `TenantUserInviteDomain.inviteQrcode` -> `WxacodeApi.fetchQrcode` -> `WxacodeApiImpl`(拼 path = page + query, ≤128 校验) -> `WechatMaGateway`(gateway/wechatma, hutool HTTP) -> 微信 `getwxacode`。
- 群分享码:`TenantController.groupQrcode`(GET tenant/group-qrcode, 入参 groupId) -> `TenantUserInviteDomain.groupQrcode` -> 同上链路; query = `groupId=<群ID>`, 落地页 pages/home/index onLoad 直取。群 ID 有效性属 IM 域, 本期不校验。

access_token: `WechatMaGateway.accessToken` -> 微信 `stable_token` -> `RedisEnum.Key.WX_MA_ACCESS_TOKEN` 缓存(expires_in-300s); 凭据走 Nacos `wx.ma.app-id/wx.ma.secret`(platform-share-config.yml)。

## 红线

- **额度**: getwxacode 为 appid 终身总量 10 万, 用尽不可恢复(已签不做计数监控); 超限后微信返回非零 errcode, 网关 Content-Type 分流落 JSON 分支抛业务异常, 不会静默出白图。若码量增长逼近额度, 迁移回 getwxacodeunlimit(scene≤32, 短 ID 映射方案)。
- path = 纯路径 + query(`inviteCode=xx&imUserId=xx` / `groupId=xx`, URL 编码), 禁止 page 配置自带查询串(41030)。
- 生成码接口无幂等必要, 但不可循环调用(每次都烧额度)。
- domain 只见 `WxacodeApi` port, HTTP 细节(微信域名/secret/token)全在 `gateway/wechatma`。
- secret 只经 Nacos `wx.ma.secret` 注入, 不进代码、不进日志。
- token 失效(40001)强制刷新后只重试一层。
- 本期不落邀请记录: 扫码绑定由前端走注册/关注流程, `user_invite` 表与奖励机制未签不施工。
- 海报合成(头像/昵称/码图/logo)是前端 canvas 职责, 后端只出码图 base64。

## 配置(Nacos)

同段管理于 `platform-share-config.yml`: 凭据 `wx.ma.app-id` / `wx.ma.secret`; 码图行为参数 `wx.ma.env-version`(trial→release, 放分环境 Data ID) / `wx.ma.page`(落地页须与小程序页面路径一致) / `wx.ma.check-path` / `wx.ma.width`。

## 验收

登录态边界(未登录拒绝)、scene 组装、码图 base64 非空、微信错误码透出(41030 页面不存在等)、token 缓存命中与 40001 重试、env-version 切 release 后 check-path 生效。
