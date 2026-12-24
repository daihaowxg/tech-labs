#!/usr/bin/env bash
set -euo pipefail

root_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$root_dir"

passed=0
failed=0

run_step() {
    local step="$1"
    shift
    ./run-step.sh "$step" "$@"
}

check_contains() {
    local label="$1"
    local expected="$2"
    local actual="$3"
    if [[ "$actual" == *"$expected"* ]]; then
        echo "  PASS  $label"
        passed=$((passed + 1))
    else
        echo "  FAIL  $label"
        echo "        期望包含: $expected"
        echo "        实际输出:"
        printf '%s\n' "$actual" | sed 's/^/          /'
        failed=$((failed + 1))
    fi
}

check_file() {
    local label="$1"
    local file="$2"
    if [[ -f "$file" ]]; then
        echo "  PASS  $label"
        passed=$((passed + 1))
    else
        echo "  FAIL  $label (缺少文件 $file)"
        failed=$((failed + 1))
    fi
}

echo "== step-01-basic =="
check_contains "默认使用基础属性" "app.env = base" "$(run_step step-01-basic)"
check_contains "-Pdev" "app.env = dev" "$(run_step step-01-basic -Pdev)"
check_contains "-Pprod" "app.env = prod" "$(run_step step-01-basic -Pprod)"
check_contains "多个 profile 后声明者优先 (-Pdev,prod)" "greeting = Hello from prod" "$(run_step step-01-basic -Pdev,prod)"
check_contains "调换命令行顺序仍以后声明者优先 (-Pprod,dev)" "greeting = Hello from prod" "$(run_step step-01-basic -Pprod,dev)"
check_contains "多次 -P 写法等价于逗号写法 (-Pprod -Pdev)" "greeting = Hello from prod" "$(run_step step-01-basic -Pprod -Pdev)"

echo "== step-02-property-activation =="
check_contains "未设置 env 时默认 dev" "app.env = dev" "$(run_step step-02-property-activation)"
check_contains "-Denv=test" "db.url = jdbc:h2:mem:test" "$(run_step step-02-property-activation -Denv=test)"
check_contains "-Denv=prod -Ddebug" "log.level = DEBUG" "$(run_step step-02-property-activation -Denv=prod -Ddebug)"

echo "== step-03-active-by-default-and-order =="
check_contains "默认环境由 activeByDefault 提供" "app.env = dev" "$(run_step step-03-active-by-default-and-order)"
check_contains "激活其它 profile 后默认 profile 失效" 'app.env = ${app.env}' "$(run_step step-03-active-by-default-and-order -Pquality)"
check_contains "profile 声明顺序优先于 -P 顺序 (a,b)" "color = blue" "$(run_step step-03-active-by-default-and-order -Pcolor-a,color-b)"
check_contains "profile 声明顺序优先于 -P 顺序 (b,a)" "color = blue" "$(run_step step-03-active-by-default-and-order -Pcolor-b,color-a)"

echo "== step-04-implicit-activators =="
output="$(run_step step-04-implicit-activators)"
check_contains "JDK 17+ 条件激活" "jdk.profile = 17+" "$output"
check_contains "macOS 条件激活" "os.profile = mac" "$output"
check_contains "文件存在条件激活" "file.profile = on" "$output"
check_contains "多个条件未全部满足时不激活 combo" "combo.profile = off" "$output"
output="$(run_step step-04-implicit-activators -Dcombo)"
check_contains "JDK 条件 + 属性条件同时满足时激活 combo" "combo.profile = on" "$output"

echo "== step-05-build-customization =="
step05="$root_dir/step-05-build-customization"
(
    cd "$step05"
    mvn -q clean package
)
check_file "默认打包名包含 dev" "$step05/target/maven-profiles-step-05-dev.jar"
check_contains "默认 jar 内使用 dev 属性" "app.env = dev" "$(java -cp "$step05/target/maven-profiles-step-05-dev.jar" io.github.daihaowxg.mavenprofiles.ProfileDemoApp)"
check_contains "默认资源目录生效" "profile=dev" "$(unzip -p "$step05/target/maven-profiles-step-05-dev.jar" deploy-note.txt)"
(
    cd "$step05"
    mvn -q clean package -Pprod
)
check_file "prod profile 改变 finalName" "$step05/target/maven-profiles-step-05-prod.jar"
check_contains "prod jar 内使用 prod 属性" "app.env = prod" "$(java -cp "$step05/target/maven-profiles-step-05-prod.jar" io.github.daihaowxg.mavenprofiles.ProfileDemoApp)"
check_contains "prod 专属资源目录生效" "profile=prod" "$(unzip -p "$step05/target/maven-profiles-step-05-prod.jar" deploy-note.txt)"
check_contains "prod profile 注入 manifest" "Build-Profile: prod" "$(unzip -p "$step05/target/maven-profiles-step-05-prod.jar" META-INF/MANIFEST.MF)"

echo "== step-06-settings-profile =="
step06="$root_dir/step-06-settings-profile"
(
    cd "$step06"
    mvn -q -s settings-demo.xml clean compile
)
output="$(java -cp "$step06/target/classes" io.github.daihaowxg.mavenprofiles.ProfileDemoApp)"
check_contains "settings.xml profile 提供属性" "app.env = from-settings" "$output"
check_contains "settings.xml profile 覆盖 POM 基础属性" "db.url = jdbc:settings://local" "$output"
(
    cd "$step06"
    mvn -q -s settings-demo.xml -Ppom-override clean compile
)
output="$(java -cp "$step06/target/classes" io.github.daihaowxg.mavenprofiles.ProfileDemoApp)"
check_contains "settings profile 优先于 POM profile" "app.env = from-settings" "$output"
check_contains "POM profile 独有属性仍生效" "pom.only = from-pom-profile" "$output"

echo "== step-07-multi-module =="
step07="$root_dir/step-07-multi-module"
(
    cd "$step07"
    mvn -q clean compile -Denv=prod -Pchild-greeting
)
check_contains "父 POM profile 效果继承到 app" "app.env = prod" "$(java -cp "$step07/app/target/classes" io.github.daihaowxg.mavenprofiles.ProfileDemoApp)"
check_contains "子模块 profile 覆盖父 POM 属性" "greeting = Hello from app child profile" "$(java -cp "$step07/app/target/classes" io.github.daihaowxg.mavenprofiles.ProfileDemoApp)"
check_contains "父 POM profile 效果继承到 lib" "app.env = prod" "$(java -cp "$step07/lib/target/classes" io.github.daihaowxg.mavenprofiles.ProfileDemoApp)"
check_contains "未定义子 profile 的模块不受影响" "greeting = Hello from parent prod profile" "$(java -cp "$step07/lib/target/classes" io.github.daihaowxg.mavenprofiles.ProfileDemoApp)"

echo
echo "通过: $passed, 失败: $failed"
if [[ $failed -gt 0 ]]; then
    exit 1
fi
