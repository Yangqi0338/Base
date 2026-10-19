# Base Agent 施工入口

改动 Base 子项目代码前，主管层先依据 `rules/skills.md` 路由，再读目标单元 `SKILL.md` 与本地 `rules/Architecture.md`、`rules/Constitution.md`、`rules/FindBugs.md`。`common/ddd/**` 统一读取 `common/ddd/SKILL.md` 和 `common/ddd/rules/`；不得假定 Agent 会自动发现任意规则目录。

代码关系必须先用 CodeGraph。运行 `codegraph status <仓库根>`；索引有待同步改动时先 `codegraph sync <仓库根>`，再用 `codegraph explore`、`callers`、`callees` 或 `impact` 查入口、调用链、跨域边界。CodeGraph 不足时才回退文本搜索，并说明缺口。

`biz/biz-*`、`common/core/core-*` 各有独立 `SKILL.md` 与 `DESIGN.md`；`common/ddd/**` 统一使用 `common/ddd/SKILL.md`、`common/ddd/DESIGN.md` 与 `common/ddd/rules/`。涉及 Java 时另读 `ddd-architecture` 与 `java-architecture`；施工结束复核代码关系并运行对应验证。
