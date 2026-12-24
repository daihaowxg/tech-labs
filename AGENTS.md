# AGENTS.md

与 [Tech Notes](https://github.com/daihaowxg/tech-notes)（站点：<https://daihaowxg.github.io/tech-notes/>）配套的公开技术实验与代码示例仓库。

## 目录与实验约定

- **镜像笔记目录**：所有实验统一放在 `<topic>/<slug>/` 下，与 `tech-notes/content/notes/<topic>/<slug>` 一一对应；`<topic>` 和 `<slug>` 均使用小写 kebab-case。
- **多语言自包含**：每个 `<topic>/<slug>/` 独立管理自己的构建文件、依赖与运行脚本（如单文件脚本、`pom.xml`、`pyproject.toml`、`go.mod`、`package.json`），不在仓库根部耦合单一语言的构建体系。
- **最小可读 README**：每个实验目录必须包含 `README.md`，至少写明：
  - 一级标题（`# 实验名称`）
  - 对应笔记链接（指向 `https://daihaowxg.github.io/tech-notes/notes/<topic>/<slug>/`）
  - 环境依赖、运行命令与预期输出/验证方式
- **双向互链约定**：
  - 实验指向笔记：`https://daihaowxg.github.io/tech-notes/notes/<topic>/<slug>/`
  - 笔记指向实验目录：`https://github.com/daihaowxg/tech-labs/tree/main/<topic>/<slug>`
  - 笔记指向具体文件：`https://github.com/daihaowxg/tech-labs/blob/main/<topic>/<slug>/<file>`
- **公开脱敏底线**：本仓库为 Public，严禁提交公司内部域名/IP、内部系统代码片段、账密、私钥、Cookie、Token、`.env` 实值文件或未脱敏业务数据。示例配置仅保留占位符或 `.env.example`，示例 IP 优先使用回环地址或 RFC 5737 文档网段（`192.0.2.0/24`、`198.51.100.0/24`、`203.0.113.0/24`）。
- **轻量可复现**：示例聚焦笔记要验证的核心机制，避免无关脚手架与大体积二进制产物；优先提供单条可执行的验证命令或自测断言。

## 命令与验证

```bash
# 结构规范与公开脱敏底线校验
python3 scripts/check_labs.py

# 若本地同级目录存在 ../tech-notes，联动校验回链目标存在性
python3 scripts/check_labs.py --notes-dir ../tech-notes
```

- **交付与推送节奏**：与 `tech-notes` 联动的实验改动先在本地完成实验验证、`check_labs.py --notes-dir ../tech-notes` 与本地提交，**默认不自动 `git push`**；待用户在 `http://localhost:1313/tech-notes/` 本地预览确认无误后再随笔记仓一并推送（除非用户明确要求直接推送）。
- **Git 提交**：采用 `type(scope): 中文描述`（如 `feat(backend): 新增 Spring 事务传播验证实验`），专有名词、命令与路径保留原文。
