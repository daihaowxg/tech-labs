# Maven Profiles 逐步练习

- **对应笔记**：
  - [Maven Profiles 是什么](https://daihaowxg.github.io/tech-notes/notes/maven/profiles/)
  - [什么是 Maven 资源过滤](https://daihaowxg.github.io/tech-notes/notes/maven/resource-filtering/)
  - [Maven 多 Profile 激活与合并顺序](https://daihaowxg.github.io/tech-notes/notes/maven/profile-activation-order/)
  - [mvn 命令参数速查](https://daihaowxg.github.io/tech-notes/notes/maven/mvn-cli-options/)
  - [Maven 主题目录](https://daihaowxg.github.io/tech-notes/notes/maven/)
- **语言与环境**：JDK 17+、Maven 3.9+

一套按主题拆分的 Maven profiles 动手练习。每个 `step-*` 都是独立的小 Maven 项目，用资源过滤把“当前生效的属性”写进 `app.properties`，再打印出来，方便直观看到每个 profile 的作用。

## 快速开始

```bash
cd maven/profiles

# 先跑一遍全部检查，确认初始环境没问题
./verify.sh

# 从第一步开始按顺序练习
./run-step.sh step-01-basic -Pprod
```

`run-step.sh` 会进入指定 step 目录执行 `mvn -q clean compile <参数>`，然后运行 `ProfileDemoApp` 打印结果。也可以进入每个 step 目录直接使用 `mvn` 命令，具体命令见各 step 的 `README.md`。

## 练习路线

| 步骤 | 主题 | 关键命令 |
| --- | --- | --- |
| [step-01-basic](step-01-basic/README.md) | 定义 profile、`-P` 显式激活、多个 profile 与声明顺序 | `-Pdev`、`-Pprod`、`-Pdev,prod` |
| [step-02-property-activation](step-02-property-activation/README.md) | 按属性激活、`!env` 默认环境、`-P` 与 `-D` 的区别 | `-Denv=prod`、`-Ddebug` |
| [step-03-active-by-default-and-order](step-03-active-by-default-and-order/README.md) | `activeByDefault` 失效的坑、profile 声明顺序 | `-Pquality`、`-Pcolor-a,color-b` |
| [step-04-implicit-activators](step-04-implicit-activators/README.md) | JDK、OS、文件条件激活与多条件 AND | `-Dcombo`、增删 `feature.flag` |
| [step-05-build-customization](step-05-build-customization/README.md) | profile 控制资源目录、`finalName`、依赖、插件 | `mvn clean package -Pprod` |
| [step-06-settings-profile](step-06-settings-profile/README.md) | `settings.xml` 中的用户级 profile 与优先级 | `-s settings-demo.xml` |
| [step-07-multi-module](step-07-multi-module/README.md) | 多模块项目中 profile 效果的继承与子模块独立性 | `mvn compile -Denv=prod -Pchild-greeting` |

## 使用建议

1. 按顺序完成每个 step 的 `README.md`：先照“运行”敲命令，再对照“观察”理解输出，最后完成“练习”。
2. 每个 step 初始状态都能通过 `./verify.sh`。练习修改后如果改乱了，用 `git restore <step 目录>` 恢复初始文件。
3. 遇到疑问时优先用这两个命令确认实际生效的配置：

```bash
mvn help:active-profiles <你的参数>
mvn help:effective-pom <你的参数>
```

## 目录说明

- `step-*`：7 个独立 Maven 练习子项目，不依赖外部父 POM，方便单独反复修改和运行。
- `run-step.sh`：编译并运行某个 step 的 `ProfileDemoApp`。
- `verify.sh`：对 7 个 step 的初始状态做端到端断言。
