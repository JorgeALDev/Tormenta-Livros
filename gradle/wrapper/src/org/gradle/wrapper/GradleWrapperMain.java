package org.gradle.wrapper;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Small Gradle bootstrap used by this project.
 * It downloads the exact distribution configured in gradle-wrapper.properties,
 * extracts it into GRADLE_USER_HOME, and forwards all command-line arguments.
 */
public final class GradleWrapperMain {
    public static void main(String[] args) {
        try {
            Path project = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
            Path propertiesPath = project.resolve("gradle/wrapper/gradle-wrapper.properties");
            if (!Files.exists(propertiesPath)) {
                throw new IOException("gradle/wrapper/gradle-wrapper.properties not found in " + project);
            }

            Properties properties = new Properties();
            try (InputStream input = Files.newInputStream(propertiesPath)) {
                properties.load(input);
            }

            String distributionUrl = properties.getProperty("distributionUrl");
            if (distributionUrl == null || distributionUrl.isBlank()) {
                throw new IOException("distributionUrl is missing from Gradle wrapper properties.");
            }

            String fileName = Paths.get(new URL(distributionUrl).getPath()).getFileName().toString();
            String distributionName = fileName.replaceFirst("-(bin|all)\\.zip$", "");
            if (distributionName.equals(fileName)) {
                distributionName = fileName.replaceFirst("\\.zip$", "");
            }

            String gradleUserHome = System.getenv("GRADLE_USER_HOME");
            Path gradleHome = gradleUserHome == null || gradleUserHome.isBlank()
                    ? Paths.get(System.getProperty("user.home"), ".gradle")
                    : Paths.get(gradleUserHome);
            Path installRoot = gradleHome.resolve("wrapper").resolve("dists")
                    .resolve("tormenta-bootstrap").resolve(distributionName);
            Files.createDirectories(installRoot);

            Path distributionHome = locateGradleHome(installRoot);
            if (distributionHome == null) {
                Path archive = installRoot.resolve(fileName);
                if (!Files.exists(archive)) {
                    download(distributionUrl, archive);
                }
                String expectedSha256 = properties.getProperty("distributionSha256Sum");
                if (expectedSha256 != null && !expectedSha256.isBlank()) {
                    verifySha256(archive, expectedSha256.trim());
                }
                extract(archive, installRoot);
                distributionHome = locateGradleHome(installRoot);
            }

            if (distributionHome == null) {
                throw new IOException("Could not locate extracted Gradle distribution under " + installRoot);
            }

            boolean windows = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
            Path executable = distributionHome.resolve("bin").resolve(windows ? "gradle.bat" : "gradle");
            if (!Files.exists(executable)) {
                throw new IOException("Gradle executable not found: " + executable);
            }

            List<String> command = new ArrayList<>();
            if (windows) {
                command.add("cmd.exe");
                command.add("/c");
            }
            command.add(executable.toString());
            command.addAll(Arrays.asList(args));

            Process process = new ProcessBuilder(command).directory(project.toFile()).inheritIO().start();
            System.exit(process.waitFor());
        } catch (Exception error) {
            System.err.println("Gradle bootstrap failed: " + error.getMessage());
            error.printStackTrace(System.err);
            System.exit(1);
        }
    }

    private static void download(String url, Path destination) throws IOException {
        System.out.println("Downloading Gradle distribution: " + url);
        URLConnection connection = new URL(url).openConnection();
        connection.setConnectTimeout(30000);
        connection.setReadTimeout(60000);
        Path temporary = destination.resolveSibling(destination.getFileName() + ".part");
        try (InputStream input = new BufferedInputStream(connection.getInputStream());
             BufferedOutputStream output = new BufferedOutputStream(Files.newOutputStream(temporary))) {
            byte[] buffer = new byte[1024 * 64];
            long total = 0;
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
                total += read;
                if (total % (16L * 1024 * 1024) < buffer.length) {
                    System.out.println("  downloaded " + (total / (1024 * 1024)) + " MB");
                }
            }
        }
        try {
            Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void verifySha256(Path file, String expected) throws Exception {
        java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
        try (InputStream input = Files.newInputStream(file)) {
            byte[] buffer = new byte[1024 * 64];
            int read;
            while ((read = input.read(buffer)) != -1) digest.update(buffer, 0, read);
        }
        String actual = java.util.HexFormat.of().formatHex(digest.digest());
        if (!actual.equalsIgnoreCase(expected)) {
            Files.deleteIfExists(file);
            throw new SecurityException("Gradle distribution SHA-256 mismatch. Expected " +
                    expected + " but got " + actual);
        }
        System.out.println("Gradle distribution checksum verified.");
    }

    private static void extract(Path archive, Path destination) throws IOException {
        System.out.println("Extracting Gradle distribution...");
        try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(Files.newInputStream(archive)))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                Path output = destination.resolve(entry.getName()).normalize();
                if (!output.startsWith(destination.normalize())) {
                    throw new IOException("Invalid path in Gradle archive.");
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(output);
                } else {
                    Files.createDirectories(output.getParent());
                    Files.copy(zip, output, StandardCopyOption.REPLACE_EXISTING);
                }
                zip.closeEntry();
            }
        }
        Files.deleteIfExists(archive);
    }

    private static Path locateGradleHome(Path root) throws IOException {
        try (var paths = Files.walk(root, 4)) {
            return paths.filter(Files::isDirectory)
                    .filter(path -> Files.exists(path.resolve("bin").resolve("gradle"))
                            || Files.exists(path.resolve("bin").resolve("gradle.bat")))
                    .findFirst().orElse(null);
        }
    }
}
