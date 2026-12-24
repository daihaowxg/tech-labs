# Step 06 - settings.xml 里的 profile

## 本步目标

- 区分**项目级 profile**（`pom.xml`，随代码提交）和**用户级 profile**（`settings.xml`，只在本机生效）。
- 知道 `settings.xml` 的 profile 只能写 `<properties>`、`<repositories>`、`<pluginRepositories>`。
- 用 `-s <文件>` 指定一份临时 settings 文件练习，不污染 `~/.m2/settings.xml`。
- 验证 settings.xml 中 profile 的属性比 POM 中 profile 的属性优先级更高。

## 运行

在 `maven-profiles-demo` 目录下执行：

```bash
./run-step.sh step-06-settings-profile
# 上面没传 -s，使用你本机 ~/.m2/settings.xml 里的 profile，本步 POM 只有 pom-override 且未激活，
# 所以看到的是 POM 基础值。

./run-step.sh step-06-settings-profile -s settings-demo.xml
# 加载 settings-demo.xml：settings-local 通过 <activeProfiles> 自动激活

./run-step.sh step-06-settings-profile -s settings-demo.xml -Ppom-override
# 同时激活 POM 里的 pom-override，对比属性优先级

mvn -s settings-demo.xml help:active-profiles
mvn -s settings-demo.xml help:effective-pom -Ppom-override
```

## 观察

- `-s settings-demo.xml` 时：
  - `app.env = from-settings`、`db.url = jdbc:settings://local`；
  - `settings.only = provided-by-settings-profile`；
  - `pom.only = base`（POM profile 未激活，使用 POM 基础值）。
- `-s settings-demo.xml -Ppom-override` 同时激活两边时：
  - 同名属性 `app.env`、`db.url`、`settings.only` 仍然是 **settings.xml 的 profile 胜出**；
  - 只有 POM profile 定义的 `pom.only = from-pom-profile` 生效，因为 settings profile 里没有这个属性。
- `help:effective-pom` 的 `<repositories>` 中可以看到 settings profile 提供的 `settings-demo-repo`。

> 注意：`settings.xml` 里的 profile 限制较多，不能声明 `<dependencies>`、`<build>` 等；需要影响依赖或构建行为时还是写在 `pom.xml`。个人的镜像、仓库、本机路径等才放 `settings.xml`。

## 练习

1. 复制 `settings-demo.xml` 为 `my-settings.xml`，删掉 `<activeProfiles>` 整段，再用 `./run-step.sh step-06-settings-profile -s my-settings.xml` 运行，观察 `settings-local` 是否生效；然后用 `-Psettings-local` 显式激活，确认生效。
2. 在 `my-settings.xml` 里新增第二个 profile `settings-extra`，设置 `db.url=jdbc:settings-extra://override`、`extra.only=from-extra`，并把两个 profile id 都写进 `<activeProfiles>`，观察同名属性由哪个 profile 覆盖（提示：外部文件中多个 profile 同时激活时，后声明的优先）。
3. 思考题：为什么团队要把“私服地址/镜像”放 `settings.xml`，而把“环境差异依赖/插件”放 `pom.xml`？试着用“换一个同事拉取仓库能否直接构建”来回答。

> 练习改完记得删掉临时生成的 `my-settings.xml`，或保持未提交状态；恢复初始状态：`git restore step-06-settings-profile`。
