# 写作与渲染示例：指数退避验证

- **对应笔记**：[写作与渲染示例](https://daihaowxg.github.io/tech-notes/notes/guide/writing-showcase/)
- **语言与环境**：Java 11+（支持单文件源码直接运行，无需额外依赖）

## 实验说明

本目录作为 `tech-labs` 与 `tech-notes` 双向互链的首个配套示例，直接对应笔记中的 `RetryBackoff` 代码块与上限退避公式 `min(base * 2^attempt, maxDelay)`，演示一个最小自包含实验应具备的目录形态与一键验证方式。

## 运行与验证

在仓库根目录执行（`-ea` 开启内置断言校验）：

```bash
java -ea guide/writing-showcase/RetryBackoff.java
```

预期输出会打印第 `0` 到 `6` 次重试的退避时长（基数 `100 ms`，上限 `3000 ms`），并在最后打印 `All RetryBackoff assertions passed.`。
