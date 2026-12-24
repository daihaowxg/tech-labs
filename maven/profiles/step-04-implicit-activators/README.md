# Step 04 - 隐式激活：JDK、OS、文件、多条件同时满足

## 本步目标

- 用 `<jdk>` 区间、`<os>`、`<file>` 让 profile 根据环境自动激活。
- 理解同一 `<activation>` 里不同类型的条件需要**全部满足**（AND）。

## 环境前提

- JDK 17 及以上（本机是 JDK 21）。
- 本机是 macOS（如果是其它系统，`os-mac` 不会激活，`os.profile` 会保持 `none`，这本身也是正确演示）。

## 运行

在 `maven-profiles-demo` 目录下执行：

```bash
./run-step.sh step-04-implicit-activators
./run-step.sh step-04-implicit-activators -Dcombo
```

查看激活结果：

```bash
cd step-04-implicit-activators
mvn help:active-profiles
mvn help:active-profiles -Dcombo
```

## 观察

不加参数时：

- `jdk.profile = 17+`：JDK 21 落在 `[17,)` 内。
- `os.profile = mac`：OS family 匹配 `mac`。
- `file.profile = on`：`src/main/resources/feature.flag` 存在，`feature-flag` 激活，`no-flag` 不满足。
- `combo.profile = off`：`combo` 要求 JDK 条件**和** `combo` 属性同时满足，缺少 `-Dcombo` 所以不激活。

加 `-Dcombo` 时：

- `combo` 的两个条件都满足，`combo.profile = on`。

## 练习

1. 把 `src/main/resources/feature.flag` 临时改名成 `feature.flag.bak`，再运行 `./run-step.sh step-04-implicit-activators`，观察 `file.profile = off`；然后把文件名改回来。
2. 新增一个 profile `jdk-and-env`，要求 `<jdk>[17,)</jdk>` 和 `<property><name>env</name><value>ci</value></property>` 同时满足时把 `combo.profile` 设为 `jdk-and-env`，并把它声明在 `combo` 后面。分别运行不带参数、`-Denv=ci`，确认只有带参数时 `combo.profile` 变成 `jdk-and-env`。
3. 把 `jdk17-plus` 的区间改成 `[21,)`，观察仍激活；再临时改成一个不包含当前版本的区间，例如 `[25,)`，观察 `jdk.profile = none`。
4. 新增一个 `<os><family>!mac</family></os>` 的 profile，在 macOS 上确认它不会被激活。

> 练习改完之后如果想恢复初始状态：`git restore step-04-implicit-activators`（记得把改名的 `feature.flag` 改回）。
