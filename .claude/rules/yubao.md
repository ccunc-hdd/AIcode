# yubao 协同协议（agent 必读）

> yubao 框架特有，**与 `base.md` 区分**：`base.md` 是跨项目通用原则，本文件是 yubao 框架特有协议。
> SessionStart hook 会自动加载本文件 + `base.md` + `arch/<arch-id>.md`。

## 5 trigger：yubao 命令写 JSON 提示调 skill

yubao 在命令运行的合适时机通过 **stdout** 写一行 skill 触发 JSON：

```json
{"action":"skill.invoke","skill":"<name>"}
```

**看到这种 JSON 后必须先调对应 skill 再继续**：

| 触发时机 | skill | yubao 触发位置 |
|---|---|---|
| `yubao worktree new <branch>` 成功后 | `superpowers:brainstorming` | `yubao worktree new` 输出末尾（stdout） |
| SessionStart 检测到 `.yubao/tasks/*.json` 有 `in_progress` 任务 | `superpowers:test-driven-development` | `yubao hook session-start` 输出末尾 |
| `yubao task claim <branch>` 成功后 | `superpowers:test-driven-development` | `yubao task claim` 输出末尾（stdout） |
| `yubao test` 失败（unit/integration/e2e） | `superpowers:systematic-debugging` | `yubao test` 失败分支（stdout） |
| `yubao task check` 检测到范围冲突 | `superpowers:brainstorming` | `yubao task check` 冲突时（stderr） |
| `yubao merge <branch>` 成功后 | `superpowers:verification-before-completion` | `yubao merge` 输出末尾（stdout） |

**协议约定**：
- 输出去向：stdout（除非冲突等错误场景走 stderr）
- 一行一个 JSON，便于 agent parse
- skill 名是稳定引用；如该 skill 在 superpowers 后续版本改名/弃用，按"找不到 skill"自行降级，不要硬失败

## 协同汇报义务（硬约束，agent 必读）

调完 `superpowers:test-driven-development` 后**必须**跑：

```bash
yubao skill invoked superpowers:test-driven-development <branch>
```

否则 yubao 装的 Stop hook（`.claude/hooks/check-coordination.mjs`）会 reject agent stop、强制你继续工作。
**不靠 LLM 自觉**，靠 Claude Code host 强制执行。

**必汇报 skill 清单**（v1）：
- `superpowers:test-driven-development` —— 任务 in_progress 期间调过后必须汇报
- 其他 skill 当前不强制（v2 再加 verification 等）

## worktree 职责划分（避免双重提示）

| 维度 | yubao 负责 | superpowers 负责 |
|---|---|---|
| 物理动作 | `yubao worktree new <branch>` | — |
| 思考方法 | — | `superpowers:using-git-worktrees` |

**冲突解决**：yubao 写 `{"skill":"superpowers:brainstorming"}` 时**不**写 using-git-worktrees 触发。**物理动作归 yubao，思考方法归 superpowers**。

## worktree 物理路径（host-aware）

`yubao worktree new <branch>` 创建的 worktree **必须**落在项目级 host 配置目录下：

- claude-code host: `<root>/.claude/worktrees/<branch>/`
- codex host: `<root>/.codex/worktrees/<branch>/`

**禁止**用 `git worktree add <path>` 直接在仓库根或其他位置创建——会绕开 yubao 的 host / paths / task 跟踪，导致后续 `yubao merge` / `yubao task` 找不到 worktree。

路径由 `yubao.execution` 决策的 host 决定；切 host（`yubao init --host=codex --switch-host`）后新 worktree 走新 host 路径，旧 worktree 仍在旧 host 路径下保留。
