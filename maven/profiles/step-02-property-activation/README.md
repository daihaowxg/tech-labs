# Step 02 - 用属性激活：`-Denv=prod` 与 `!env` 默认值

## 本步目标

- 用 `<activation><property>` 按属性自动激活 profile。
- 用 `<name>!env</name>` 实现“没有指定环境时用 dev”。
- 区分 `-Denv=prod`（设置属性，匹配激活条件）和 `-Penv-prod`（按 id 直接激活）。

## 运行

在 `maven-profiles-demo` 目录下执行：

```bash
./run-step.sh step-02-property-activation                  # env 未定义 -> env-dev
./run-step.sh step-02-property-activation -Denv=test       # -> env-test
./run-step.sh step-02-property-activation -Denv=prod       # -> env-prod
./run-step.sh step-02-property-activation -Denv=prod -Ddebug
./run-step.sh step-02-property-activation -Ddebug          # env-dev + debug
```

查看激活了哪些 profile：

```bash
cd step-02-property-activation
mvn help:active-profiles -Denv=prod
mvn help:active-profiles -Denv=prod -Ddebug
mvn help:active-profiles -Penv-prod
```

## 观察

1. **不传参数**：`env` 未定义，`env-dev` 的 `<name>!env</name>` 成立，默认走 dev。
2. **`-Denv=test`**：`env` 已定义，`env-dev` 不成立；`env-test` 的 `env=test` 成立，走 test。
3. **`-Ddebug`**：`debug` 属性存在即可激活 `debug` profile，与 `env` 系列互不影响。
4. **`-Penv-prod` 的小坑**：它只是按 id 强制激活 `env-prod`，并没有设置属性 `env`，所以 `env-dev` 的 `!env` 条件也成立，两个 profile 同时激活。因为 `env-prod` 声明在后面，输出看起来还是 prod；用 `help:active-profiles -Penv-prod` 可以看到两个都在。

   想只保留 prod，可以：

   ```bash
   ./run-step.sh step-02-property-activation -Penv-prod -P=-env-dev
   ```

   或者按设计意图用 `-Denv=prod`。

## 练习

1. 新增 `env-staging` profile，当 `env=staging` 时把 `db.url` 设为 `jdbc:h2:mem:staging`，执行 `./run-step.sh step-02-property-activation -Denv=staging` 验证。
2. 把 `!env` 改成 `env=dev` 再执行 `-Denv=dev`，对比“默认值”和“显式环境值”两种写法。
3. 试试 `./run-step.sh step-02-property-activation -Denv=unknown`，观察没有任何 env profile 命中时的兜底输出；想一想在真实项目里怎样尽早报错（例如用 enforcer 插件校验属性）。

> 练习改完之后如果想恢复初始状态：`git restore step-02-property-activation`。
