# biz-user 关注能力

## 已确认链路

`UserFollowController` -> `SecurityUtils.getAccountId()` -> `UserFollowDomain.follow/unfollow/isFollowed` -> `UserFollowRepository`。

## 红线

- 不得关注自己。
- 重复关注幂等成功。
- following 与 follower 方向不可混淆。
- 本域只维护关系，不直接读取其他域用户详情。

## 验收

自关注、重复关注、取消关注、列表方向、空分页和身份边界必须验证。
