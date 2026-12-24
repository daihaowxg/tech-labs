# Step 03 - `activeByDefault` 的坑与 profile 声明顺序

## 本步目标

- 亲眼看到 `activeByDefault` 在“同 POM 有其它 profile 被激活”时失效。
- 验证多个 profile 同时激活时，**声明顺序靠后的优先**，与 `-P` 顺序无关。

## 运行

在 `maven-profiles-demo` 目录下执行：

```bash
./run-step.sh step-03-active-by-default-and-order
./run-step.sh step-03-active-by-default-and-order -Pquality
./run-step.sh step-03-active-by-default-and-order -Pcolor-a,color-b
./run-step.sh step-03-active-by-default-and-order -Pcolor-b,color-a
```

对照查看激活结果：

```bash
cd step-03-active-by-default-and-order
mvn help:active-profiles
mvn help:active-profiles -Pquality
mvn help:effective-pom -Pquality
```

## 观察

### 1. `activeByDefault` 失效的坑

- 不加参数时：`default-dev` 因为 `activeByDefault=true` 激活，输出 `app.env = dev`、`greeting = Hello from default-dev`。
- 加 `-Pquality` 时：`quality` 是同一个 POM 里被显式激活的 profile，于是 `default-dev` 的 `activeByDefault` **自动失效**。由于基础属性里没有给 `app.env`、`greeting` 兜底，输出里直接残留了未替换的 `${app.env}`、`${greeting}`。

这正是为什么真实项目里不建议把关键默认值只放在 `activeByDefault` profile 里。常见修法：

1. 把通用默认值放到 profile 外面的 `<properties>` 兜底；
2. 或把默认 profile 改成用 `<property><name>!env</name></property>` 之类的互补条件激活（见 Step 02）。

### 2. 声明顺序决定覆盖

`color-a` 和 `color-b` 都设置 `color`，`color-b` 在 POM 里声明在后面。无论命令行写 `-Pcolor-a,color-b` 还是 `-Pcolor-b,color-a`，结果都是 `color = blue`。

注意：这两个 profile 激活时 `default-dev` 同样会失效，所以这个命令只关心 `color` 即可。

## 练习

1. 修复默认值坑：把 `app.env=dev`、`greeting=Hello from default-dev` 移到基础 `<properties>` 中（保持 `default-dev` 已删除或不再依赖它），确认 `-Pquality` 时不再出现 `${...}` 残留，且 `quality.enabled = true`。
2. 另一种修法：把 `default-dev` 的 `<activation>` 改成 `<property><name>!env</name></property>`，再执行 `-Pquality` 和 `-Pcolor-a`，观察默认 profile 是否仍激活。
3. 把 `color-b` 移到 `color-a` 前面声明，再执行 `-Pcolor-a,color-b`，确认结果变成 `color = red`。

> 练习改完之后如果想恢复初始状态：`git restore step-03-active-by-default-and-order`。
