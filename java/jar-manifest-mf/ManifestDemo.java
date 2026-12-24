import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

public final class ManifestDemo {
    private static final String CRLF = "\r\n";
    private static final Path LAB_DIR = Path.of("").toAbsolutePath();
    private static final Path SRC_DIR = LAB_DIR.resolve("src");
    private static final Path BUILD_DIR = LAB_DIR.resolve("build");
    private static final Path CLASSES_DIR = BUILD_DIR.resolve("classes");

    public static void main(String[] args) throws Exception {
        if (!Files.isDirectory(SRC_DIR.resolve("demo"))) {
            throw new IllegalStateException("请在实验目录 java/jar-manifest-mf 下运行，或执行 ./run.sh");
        }
        cleanBuildDir();
        compileSources();
        step1PlainJar();
        step2MainClassAndMetadata();
        step3ClassPath();
        step4WrappedLongLine();
        System.out.println("全部断言通过：META-INF/MANIFEST.MF 的 4 个关键行为与预期一致。");
    }

    private static void step1PlainJar() throws Exception {
        section("1. 只有 Manifest-Version 的清单：java -jar 找不到入口");
        Path jarPath = BUILD_DIR.resolve("plain.jar");
        writeJar(jarPath, newManifest(), entriesFrom("demo/Hello.class"));
        printManifest(jarPath);

        RunResult result = runJava(LAB_DIR, "-jar", relative(jarPath));
        System.out.println("$ java -jar " + relative(jarPath));
        System.out.println(result.output());
        check(result.exitCode() != 0, "没有 Main-Class 时 java -jar 启动失败（exit=" + result.exitCode() + "）");
    }

    private static void step2MainClassAndMetadata() throws Exception {
        section("2. 加上 Main-Class、实现信息和分段：java -jar 启动并读出清单");
        Path jarPath = BUILD_DIR.resolve("hello.jar");
        Manifest manifest = newManifest();
        manifest.getMainAttributes().putValue("Main-Class", "demo.Hello");
        manifest.getMainAttributes().putValue("Implementation-Title", "manifest-demo");
        manifest.getMainAttributes().putValue("Implementation-Version", "1.0.0");
        Attributes section = new Attributes();
        section.putValue("X-Role", "entry-point");
        manifest.getEntries().put("demo/Hello.class", section);
        writeJar(jarPath, manifest, entriesFrom("demo/Hello.class"));
        printManifest(jarPath);

        try (JarFile jar = new JarFile(jarPath.toFile(), false)) {
            Manifest readBack = jar.getManifest();
            Attributes readSection = readBack.getAttributes("demo/Hello.class");
            System.out.println("Manifest API: Main-Class = " + readBack.getMainAttributes().getValue("Main-Class"));
            System.out.println("Manifest API: demo/Hello.class 分段 X-Role = "
                    + (readSection == null ? null : readSection.getValue("X-Role")));
        }

        RunResult result = runJava(LAB_DIR, "-jar", relative(jarPath));
        System.out.println("$ java -jar " + relative(jarPath));
        System.out.println(result.output());
        check(result.exitCode() == 0, "带 Main-Class 时 java -jar 正常退出");
        check(result.output().contains("Hello from demo.Hello"), "输出证明 Main-Class 指向 demo.Hello");
        check(result.output().contains("Implementation-Title = manifest-demo"), "程序从自身 MANIFEST.MF 读到了 Implementation-Title");
        check(result.output().contains("Implementation-Version = 1.0.0"), "程序从自身 MANIFEST.MF 读到了 Implementation-Version");
    }

    private static void step3ClassPath() throws Exception {
        section("3. Class-Path：相对 JAR 所在目录解析依赖，与当前工作目录无关");
        Path libJar = BUILD_DIR.resolve("libs/greet.jar");
        writeJar(libJar, newManifest(), entriesFrom("demo/Greeter.class"));

        Path noClassPathJar = BUILD_DIR.resolve("app-no-classpath.jar");
        Manifest withoutClassPath = newManifest();
        withoutClassPath.getMainAttributes().putValue("Main-Class", "demo.App");
        writeJar(noClassPathJar, withoutClassPath, entriesFrom("demo/App.class"));

        Path appJar = BUILD_DIR.resolve("app.jar");
        Manifest withClassPath = newManifest();
        withClassPath.getMainAttributes().putValue("Main-Class", "demo.App");
        withClassPath.getMainAttributes().putValue("Class-Path", "libs/greet.jar");
        writeJar(appJar, withClassPath, entriesFrom("demo/App.class"));

        Path otherCwd = Files.createDirectories(BUILD_DIR.resolve("somewhere-else"));

        System.out.println("先看没有 Class-Path 的 app-no-classpath.jar：");
        printManifest(noClassPathJar);
        RunResult missing = runJava(otherCwd, "-jar", "../app-no-classpath.jar");
        System.out.println("$ (cd " + relative(otherCwd) + " && java -jar ../app-no-classpath.jar)");
        System.out.println(missing.output());
        check(missing.exitCode() != 0 && missing.output().contains("Greeter"),
                "没有 Class-Path 时找不到依赖类 Greeter（exit=" + missing.exitCode() + "）");

        System.out.println();
        System.out.println("再给 app.jar 加上 Class-Path: libs/greet.jar：");
        printManifest(appJar);
        RunResult ok = runJava(otherCwd, "-jar", "../app.jar");
        System.out.println("$ (cd " + relative(otherCwd) + " && java -jar ../app.jar)");
        System.out.println(ok.output());
        check(ok.exitCode() == 0, "Class-Path 让 java -jar 找到依赖");
        check(ok.output().contains("App says: Hello from libs/greet.jar"), "输出证明依赖来自 build/libs/greet.jar");
    }

    private static void step4WrappedLongLine() throws Exception {
        section("4. 超长属性值自动折行：续行以一个空格开头，单行不超过 72 字节");
        String value = "This value is deliberately longer than seventy-two bytes so the JDK manifest writer must wrap it onto continuation lines.";
        Path jarPath = BUILD_DIR.resolve("wrapped.jar");
        Manifest manifest = newManifest();
        manifest.getMainAttributes().putValue("X-Description", value);
        writeJar(jarPath, manifest, entriesFrom("demo/Hello.class"));

        // ISO-8859-1 下 1 个字节对应 1 个 char，便于直接统计物理行字节数。
        String rawText = new String(rawManifestBytes(jarPath), StandardCharsets.ISO_8859_1);
        String[] lines = rawText.split(CRLF, -1);
        int lineCount = rawText.endsWith(CRLF) ? lines.length - 1 : lines.length;
        System.out.println("--- " + relative(jarPath) + " :: META-INF/MANIFEST.MF（按物理行统计）---");
        int continuationLines = 0;
        boolean allWithinLimit = true;
        for (int i = 0; i < lineCount; i++) {
            String line = lines[i];
            int bytes = line.length();
            if (line.startsWith(" ")) {
                continuationLines++;
            }
            if (bytes > 72) {
                allWithinLimit = false;
            }
            System.out.printf("%2d | %2d bytes | %s%n", i + 1, bytes, line);
        }
        check(allWithinLimit, "每个物理行都不超过 72 字节");
        check(continuationLines >= 1, "超长值被折到续行（检测到 " + continuationLines + " 个以空格开头的续行）");
        try (JarFile jar = new JarFile(jarPath.toFile(), false)) {
            String readBack = jar.getManifest().getMainAttributes().getValue("X-Description");
            check(value.equals(readBack), "用 Manifest API 读回时续行自动拼回完整值");
        }
    }

    private static void compileSources() throws IOException {
        System.out.println("== 0. 编译示例类 ==");
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("需要 JDK（找不到 JavaCompiler），不能只用 JRE 运行");
        }
        List<String> args = new ArrayList<>(List.of("-d", CLASSES_DIR.toString()));
        try (var paths = Files.walk(SRC_DIR)) {
            paths.filter(path -> path.toString().endsWith(".java"))
                    .sorted()
                    .forEach(path -> args.add(path.toString()));
        }
        int exitCode = compiler.run(null, null, null, args.toArray(String[]::new));
        if (exitCode != 0) {
            throw new IllegalStateException("javac 编译失败，退出码 " + exitCode);
        }
        System.out.println("javac -> " + relative(CLASSES_DIR));
    }

    private record RunResult(int exitCode, String output) {
    }

    private static RunResult runJava(Path workingDir, String... args) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.addAll(Arrays.asList(args));
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(workingDir.toFile());
        builder.redirectErrorStream(true);
        Process process = builder.start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        return new RunResult(process.waitFor(), output);
    }

    private static Manifest newManifest() {
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        return manifest;
    }

    private static Map<String, byte[]> entriesFrom(String... classFiles) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        for (String classFile : classFiles) {
            entries.put(classFile, Files.readAllBytes(CLASSES_DIR.resolve(classFile)));
        }
        return entries;
    }

    private static void writeJar(Path jarPath, Manifest manifest, Map<String, byte[]> entries) throws IOException {
        Files.createDirectories(jarPath.getParent());
        try (OutputStream out = Files.newOutputStream(jarPath);
                JarOutputStream jar = new JarOutputStream(out, manifest)) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                jar.putNextEntry(new JarEntry(entry.getKey()));
                jar.write(entry.getValue());
                jar.closeEntry();
            }
        }
    }

    private static byte[] rawManifestBytes(Path jarPath) throws IOException {
        try (JarFile jar = new JarFile(jarPath.toFile(), false)) {
            JarEntry entry = jar.getJarEntry("META-INF/MANIFEST.MF");
            if (entry == null) {
                throw new IllegalStateException("JAR 内没有 META-INF/MANIFEST.MF：" + jarPath);
            }
            try (InputStream in = jar.getInputStream(entry)) {
                return in.readAllBytes();
            }
        }
    }

    private static void printManifest(Path jarPath) throws IOException {
        String text = new String(rawManifestBytes(jarPath), StandardCharsets.UTF_8);
        if (text.endsWith(CRLF)) {
            text = text.substring(0, text.length() - CRLF.length());
        }
        System.out.println("--- " + relative(jarPath) + " :: META-INF/MANIFEST.MF ---");
        String[] lines = text.split(CRLF, -1);
        for (int i = 0; i < lines.length; i++) {
            System.out.printf("%2d | %s%n", i + 1, lines[i]);
        }
        System.out.println("--- 清单结束 ---");
    }

    private static void cleanBuildDir() throws IOException {
        if (Files.exists(BUILD_DIR)) {
            try (var paths = Files.walk(BUILD_DIR)) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.delete(path);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
            }
        }
        Files.createDirectories(CLASSES_DIR);
    }

    private static String relative(Path path) {
        return LAB_DIR.relativize(path.toAbsolutePath()).toString();
    }

    private static void section(String title) {
        System.out.println();
        System.out.println("== " + title + " ==");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("断言失败：" + message);
        }
        System.out.println("  [PASS] " + message);
    }
}
