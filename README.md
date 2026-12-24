# Tech Labs

个人技术实验与可运行代码示例仓库，与 [Tech Notes](https://daihaowxg.github.io/tech-notes/)（[GitHub](https://github.com/daihaowxg/tech-notes)）配套维护。

## 目录约定

仓库按笔记主题镜像 `tech-notes/content/notes/<topic>/<slug>` 结构，支持多语言共存，每个实验目录保持自包含且可独立运行：

```text
tech-labs/
├── <topic>/
│   └── <slug>/
│       ├── README.md          # 实验目标、对应笔记链接、运行与验证命令
│       └── ...                # 自包含源码、依赖清单或测试脚本
└── scripts/
    └── check_labs.py          # 结构规范、互链与公开脱敏底线校验
```

## 快速体验

以首个配套示例 [guide/writing-showcase](./guide/writing-showcase/) 为例（需 JDK 11+）：

```bash
java -ea guide/writing-showcase/RetryBackoff.java
```

## 新建实验

1. 按对应笔记路径创建 `<topic>/<slug>/`（均为小写 kebab-case，与 `tech-notes` 保持一致）。
2. 在目录内放置 `README.md` 与最小可运行代码，在 `README.md` 中写明「对应笔记」链接与本地运行命令。
3. 运行底线校验脚本确认目录规范、链接与公开脱敏无问题：

```bash
python3 scripts/check_labs.py
```

若本机同级目录存在 `../tech-notes`，可附加 `--notes-dir ../tech-notes` 一并校验回链目标是否存在：

```bash
python3 scripts/check_labs.py --notes-dir ../tech-notes
```

协作约定与公开脱敏要求见 [AGENTS.md](./AGENTS.md)。
