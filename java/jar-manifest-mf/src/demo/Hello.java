package demo;

import java.io.InputStream;
import java.util.jar.Manifest;

public final class Hello {
    public static void main(String[] args) throws Exception {
        System.out.println("Hello from demo.Hello");
        try (InputStream in = Hello.class.getResourceAsStream("/META-INF/MANIFEST.MF")) {
            if (in == null) {
                System.out.println("当前 JAR 没有 META-INF/MANIFEST.MF");
                return;
            }
            Manifest manifest = new Manifest(in);
            System.out.println("Implementation-Title = " + manifest.getMainAttributes().getValue("Implementation-Title"));
            System.out.println("Implementation-Version = " + manifest.getMainAttributes().getValue("Implementation-Version"));
        }
    }
}
