# JAR 清单 META-INF/MANIFEST.MF 实测

- **对应笔记**：[META-INF/MANIFEST.MF 是什么](https://daihaowxg.github.io/tech-notes/notes/java/jar-manifest-mf/)
- **语言与环境**：JDK 17+（实测 JDK 21.0.9，仅使用 JDK 标准库，无需 Maven 与第三方依赖）

## 实验说明

`run.sh` 通过 `ManifestDemo.java` 调用 `javac` 编译 `src/demo/` 下的 3 个示例类，再用 `java.util.jar` API 构建 4 组 JAR，并真实执行 `java -jar` 验证清单的作用：

| 步骤 | 产物 | 观察点 |
| --- | --- | --- |
| 1 | `build/plain.jar` | 清单只有 `Manifest-Version`，`java -jar` 报没有主清单属性 |
| 2 | `build/hello.jar` | `Main-Class` 决定入口；程序从自身清单读取 `Implementation-Title` 与 `Implementation-Version`；`Name:` 分段属性 |
| 3 | `build/app.jar`、`build/libs/greet.jar` | `Class-Path: libs/greet.jar` 相对 JAR 所在目录解析，与当前工作目录无关；缺少该属性时 `NoClassDefFoundError` |
| 4 | `build/wrapped.jar` | 超长 `X-Description` 自动折行，续行以空格开头，每个物理行不超过 72 字节 |

## 运行与验证

```bash
cd java/jar-manifest-mf
./run.sh
```

脚本会逐项打印 `[PASS]`，最后输出 `全部断言通过：META-INF/MANIFEST.MF 的 4 个关键行为与预期一致。`；任一断言失败会抛出 `AssertionError` 并以非零状态退出。

## 手动查看

`build/` 下的产物会保留，可以继续用 JDK 或系统工具观察：

```bash
# 不解压查看清单
unzip -p build/hello.jar META-INF/MANIFEST.MF

# 直接运行可执行 JAR
java -jar build/hello.jar

# 从其它目录启动，Class-Path 仍相对 build/app.jar 解析
(cd build/somewhere-else && java -jar ../app.jar)

# 没有 Main-Class 的 JAR 会启动失败
java -jar build/plain.jar
```

## 目录说明

- `ManifestDemo.java`：构建 JAR、打印原始清单、运行 `java -jar` 并断言结果。
- `src/demo/Hello.java`：运行时读取自身 `/META-INF/MANIFEST.MF` 中的实现信息。
- `src/demo/App.java`、`src/demo/Greeter.java`：演示 `Class-Path` 依赖。
- `run.sh`：一键入口；`build/` 为生成产物目录（已在 `.gitignore` 中忽略）。
