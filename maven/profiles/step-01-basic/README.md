# Step 01 - 基础：用 `-P` 显式激活 profile

## 本步目标

- 在 `pom.xml` 中定义 profile，在 profile 里写 `<properties>`。
- 用 `-P<id>` 显式激活 profile，观察属性覆盖基础属性的效果。
- 会看 `help:active-profiles` 和 `help:effective-pom`。

`src/main/resources/app.properties` 开启了资源过滤，里面的 `${app.env}`、`${greeting}` 会替换成当前生效的属性，然后由小程序打印出来。

## 运行

在 `maven/profiles` 目录下执行：

```bash
./run-step.sh step-01-basic                  # 不激活 profile，使用基础属性
./run-step.sh step-01-basic -Pdev
./run-step.sh step-01-basic -Pprod
./run-step.sh step-01-basic -Pdev,prod       # 同时激活多个（pom.xml 中 prod 声明在 dev 后，故 prod 优先）
./run-step.sh step-01-basic -Pprod,dev       # 调换命令行顺序，依然是 pom.xml 中后声明的 prod 优先
./run-step.sh step-01-basic -Pprod -Pdev     # 多次 -P 写法等价于逗号写法，同样是 prod 优先
```

也可以进入本目录直接用 Maven：

```bash
cd step-01-basic
mvn -q clean compile -Pprod
java -cp target/classes io.github.daihaowxg.mavenprofiles.ProfileDemoApp

mvn help:active-profiles -Pprod
mvn help:effective-pom -Pprod
```

## 观察

- 不传 `-P` 时输出 `app.env = base`。
- `-Pdev` 把 `app.env`、`greeting` 替换为 dev 的值；`-Pprod` 替换为 prod 的值。
- `-Pdev,prod` 和 `-Pprod,dev` 结果一样，都是 `prod` 生效：**多个 profile 同时激活时按 POM 中声明的先后顺序，后声明的覆盖先声明的**，与 `-P` 里的顺序无关。
- `help:active-profiles` 会列出当前激活的 profile 及来源（`pom` 或 `settings.xml`）。
- `help:effective-pom` 输出合并后的最终 POM，可以搜索 `app.env` 看最终属性值。

## 练习

1. 新增一个 `staging` profile，设置 `app.env=staging`、`greeting=Hello from staging`，用 `-Pstaging` 验证。
2. 把 `dev` 移到 `prod` 后面声明，再执行 `-Pdev,prod`，观察什么变了。
3. 用 `-P!prod`（引号或写成 `-P=-prod`）排除一个通过 `activeByDefault` 激活的 profile——本步还没有默认 profile，可以留到 Step 03 再做。

> 练习改完之后如果想恢复初始状态：`git restore step-01-basic`。
