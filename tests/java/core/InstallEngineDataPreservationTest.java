package core;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class InstallEngineDataPreservationTest {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("bigm-install-preserve");
        try {
            Path install = root.resolve("install"), payload = root.resolve("payload");
            Files.createDirectories(install.resolve("portable-data/profile"));
            Files.createDirectories(install.resolve("Support"));
            Files.createDirectories(payload.resolve("portable-data/profile"));
            Files.createDirectories(payload.resolve("Support"));
            Files.writeString(install.resolve("run-rigel.sh"), "old");
            Files.writeString(install.resolve("old-runtime.txt"), "remove me");
            Files.writeString(install.resolve("portable-data/profile/cookies.store"), "login-state");
            Files.writeString(install.resolve("portable-data/profile/settings.properties"), "user-settings");
            Files.writeString(install.resolve("Support/cookies.store"), "support-backup");
            Files.writeString(payload.resolve("run-rigel.sh"), "new-runtime");
            Files.writeString(payload.resolve("portable-data/profile/cookies.store"), "malicious-release-state");
            Files.writeString(payload.resolve("Support/cookies.store"), "malicious-release-backup");

            InstallEngine.rsyncPayloadOverInstall(payload, install,
                    List.of("portable-data", "Support", "profile", "portable", "data"));
            require(Files.readString(install.resolve("run-rigel.sh")).equals("new-runtime"),
                    "runtime not updated: " + Files.readString(install.resolve("run-rigel.sh")));
            require(!Files.exists(install.resolve("old-runtime.txt")), "obsolete runtime survived");
            require(Files.readString(install.resolve("portable-data/profile/cookies.store"))
                    .equals("login-state"), "login cookie overwritten");
            require(Files.readString(install.resolve("portable-data/profile/settings.properties"))
                    .equals("user-settings"), "settings overwritten");
            require(Files.readString(install.resolve("Support/cookies.store"))
                    .equals("support-backup"), "Support backup overwritten");
            System.out.println("Per-app update preservation passed: runtime replaced, user data untouched");
        } finally {
            try (var paths = Files.walk(root)) {
                for (Path p : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
            }
        }
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
