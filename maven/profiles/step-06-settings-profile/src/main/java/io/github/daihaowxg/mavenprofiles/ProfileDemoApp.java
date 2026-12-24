package io.github.daihaowxg.mavenprofiles;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.TreeSet;

public final class ProfileDemoApp {

    private ProfileDemoApp() {
    }

    public static void main(String[] args) throws IOException {
        Properties properties = new Properties();
        try (InputStream in = ProfileDemoApp.class.getResourceAsStream("/app.properties")) {
            if (in == null) {
                throw new IllegalStateException("app.properties not found on classpath");
            }
            properties.load(in);
        }

        System.out.println("== " + properties.getProperty("app.name", "maven-profiles-demo") + " ==");
        for (String key : new TreeSet<>(properties.stringPropertyNames())) {
            if (!"app.name".equals(key)) {
                System.out.println(key + " = " + properties.getProperty(key));
            }
        }
    }
}
