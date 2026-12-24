# Step 07 - 多模块项目里的 profile 继承

## 本步目标

- 验证：**父 POM 的 profile 定义不会被子模块继承，但父 POM profile 激活后的效果（属性、插件配置等）会继承给子模块。**
- 验证：子模块自己的 profile 只影响自己，不影响兄弟模块。
- 验证：在子模块目录单独构建时，同样能触发父 POM 中的 profile。

## 运行

在 `maven-profiles-demo/step-07-multi-module` 目录下执行：

```bash
mvn -q clean compile -Denv=prod
java -cp app/target/classes io.github.daihaowxg.mavenprofiles.ProfileDemoApp
java -cp lib/target/classes io.github.daihaowxg.mavenprofiles.ProfileDemoApp

# 同时激活 app 模块独有的 child-greeting
mvn -q clean compile -Denv=prod -Pchild-greeting
java -cp app/target/classes io.github.daihaowxg.mavenprofiles.ProfileDemoApp
java -cp lib/target/classes io.github.daihaowxg.mavenprofiles.ProfileDemoApp

# 打包并检查父 POM 的 jar 插件配置是否被继承
mvn -q clean package -Denv=prod
unzip -p app/target/maven-profiles-step-07-app-1.0-SNAPSHOT.jar META-INF/MANIFEST.MF
unzip -p lib/target/maven-profiles-step-07-lib-1.0-SNAPSHOT.jar META-INF/MANIFEST.MF

# 在子模块目录单独构建，-Denv=prod 依然会激活父 POM 的 env-prod
cd app
mvn -q clean compile -Denv=prod
java -cp target/classes io.github.daihaowxg.mavenprofiles.ProfileDemoApp
```

也可以试试父 POM 里的另一个 profile：

```bash
mvn -q clean compile -Denv=test
java -cp app/target/classes io.github.daihaowxg.mavenprofiles.ProfileDemoApp
```

## 观察

- `-Denv=prod`：父 POM 的 `env-prod` 被激活，两个模块都输出 `app.env = prod`、`greeting = Hello from parent prod profile`、`db.url = jdbc:oracle:...`。
- `-Denv=prod -Pchild-greeting`：`app` 因为自己的 `child-greeting` profile 声明了 `greeting`，输出 `Hello from app child profile`；`lib` 没有这个 profile，仍是父 POM profile 继承来的 `Hello from parent prod profile`。
- 两个 jar 的 manifest 都包含 `Inherited-Profile: prod`，这是父 POM `<build><plugins>` 中 `maven-jar-plugin` 配置被继承的结果。
- 在 `app` 目录里单独运行 `mvn compile -Denv=prod` 仍然生效：父 POM 通过默认 `../pom.xml` 被加载，激活条件在父 POM 上照常计算。

## 练习

1. 在 `lib/pom.xml` 中新增一个**没有任何 `<activation>`**、id 为 `env-prod` 的 profile，设置 `<greeting>Hello from lib same-id profile</greeting>`。执行 `mvn -q clean compile -Denv=prod` 后分别看 app 和 lib 的输出，确认 lib 是否变化？再给这个 profile 加上 `<activation><property><name>env</name><value>prod</value></property></activation>`，重新执行，观察 lib 的输出是否被自己的 profile 覆盖，而 app 仍使用父 POM profile 的 greeting。
2. 在父 POM 中新增 `env-staging` profile（`app.env=staging`、`db.url=jdbc:h2:mem:staging`、`greeting=Hello from parent staging profile`），用 `-Denv=staging` 验证两个模块同时生效。
3. 在 `app` 模块里新增只属于 app 的 profile `app-debug`，设置 `<app.env>app-debug</app.env>`，用 `-Papp-debug` 运行，观察 app 变成 `app-debug` 而 lib 保持默认 `dev`。

> 练习改完之后如果想恢复初始状态：`git restore step-07-multi-module`。
