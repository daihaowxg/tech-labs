# Step 05 - profile 定制构建：finalName、资源目录、依赖、插件

## 本步目标

- 在 profile 里写的不只是属性，还可以影响打包结果：
  - `${app.env}` 参与 `<finalName>`，改变产物文件名；
  - `<resources>` 按 `${app.env}` 选择 `src/main/resources-<env>` 专属目录；
  - `prod` profile 追加 `commons-lang3` 依赖；
  - `prod` profile 配置 `maven-jar-plugin` 写入 manifest。

## 运行

在 `maven/profiles` 目录下执行：

```bash
cd step-05-build-customization

mvn -q clean package
ls -l target/*.jar
java -cp target/maven-profiles-step-05-dev.jar io.github.daihaowxg.mavenprofiles.ProfileDemoApp
unzip -p target/maven-profiles-step-05-dev.jar deploy-note.txt

mvn -q clean package -Pprod
ls -l target/*.jar
java -cp target/maven-profiles-step-05-prod.jar io.github.daihaowxg.mavenprofiles.ProfileDemoApp
unzip -p target/maven-profiles-step-05-prod.jar deploy-note.txt
unzip -p target/maven-profiles-step-05-prod.jar META-INF/MANIFEST.MF

mvn -q clean package -Pstaging
ls -l target/*.jar
```

> 说明：`unzip -p <jar> <文件>` 会把 jar 包内指定文件的内容直接输出到终端，不会解压到当前目录。上面的两条命令分别用来查看 `deploy-note.txt` 的过滤结果和 `META-INF/MANIFEST.MF`；查看 jar 内文件列表可用 `unzip -l <jar>`。命令细节见 [unzip -p 是什么](https://daihaowxg.github.io/tech-notes/notes/tools/unzip-p/)。

确认 prod profile 里的依赖也进入了有效 POM：

```bash
mvn help:effective-pom -Pprod | grep -A4 commons-lang3
```

## 观察

- 默认构建产物是 `target/maven-profiles-step-05-dev.jar`，manifest 里没有 `Build-Profile`，`deploy-note.txt` 来自 `resources-dev`。
- `-Pprod` 后产物变成 `target/maven-profiles-step-05-prod.jar`，`deploy-note.txt` 来自 `resources-prod`，manifest 多出 `Build-Profile: prod`，`commons-lang3` 也进入了依赖声明。
- `-Pstaging` 后产物变成 `...-staging.jar`，`deploy-note.txt` 中 `banner=Staging build`。
- 资源目录用的是 `<directory>src/main/resources-${app.env}</directory>`：profile 改属性，构建配置随属性联动，这是 profile 很常见的用法。

## 练习

1. 新增 `sandbox` profile：设置 `app.env=sandbox`、`db.url=jdbc:h2:mem:sandbox`、`banner=Sandbox build`；新建 `src/main/resources-sandbox/deploy-note.txt`（内容写 `profile=${app.env}` 等占位符）；执行 `mvn -q clean package -Psandbox`，确认 jar 名、`deploy-note.txt`、控制台输出都切换成 sandbox。
2. 让 `prod` profile 给 `maven-jar-plugin` 的 manifest 再加一个 `<Build-Timestamp>${maven.build.timestamp}</Build-Timestamp>`，重新打包查看 manifest。（提示：需要在基础属性里定义 `<maven.build.timestamp.format>` 或直接使用）。
3. 思考题：如果 `prod` 需要一套完全不同的 Java 源码目录，应该怎样用 `<build><sourceDirectory>` 在 profile 里切换？比较“多套源码目录”和“同一份源码 + 配置差异”的维护成本。

> 练习改完之后如果想恢复初始状态：`git restore step-05-build-customization`。
