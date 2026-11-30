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

            System.setProperty("bigm.root", root.toString());
            Path rollback = Paths.portableData().resolve("rollback");
            Path oldSnapshot = rollback.resolve("rigel-100"), newSnapshot = rollback.resolve("rigel-200");
            Path otherSnapshot = rollback.resolve("other-100");
            Files.createDirectories(oldSnapshot); Files.createDirectories(newSnapshot); Files.createDirectories(otherSnapshot);
            Files.writeString(oldSnapshot.resolve("old.txt"), "old");
            Files.writeString(newSnapshot.resolve("new.txt"), "new");
            Files.writeString(otherSnapshot.resolve("keep.txt"), "keep");
            Files.setLastModifiedTime(oldSnapshot, java.nio.file.attribute.FileTime.fromMillis(100));
            Files.setLastModifiedTime(newSnapshot, java.nio.file.attribute.FileTime.fromMillis(200));
            InstallEngine.pruneRollbackSnapshots("rigel");
            require(!Files.exists(oldSnapshot), "old rollback was not pruned");
            require(Files.exists(newSnapshot), "newest rollback was deleted");
            require(Files.exists(otherSnapshot), "unrelated app rollback was deleted");

            Path staging = Paths.portableData().resolve("staging");
            Path stale = staging.resolve("stale"), recent = staging.resolve("recent");
            Files.createDirectories(stale); Files.createDirectories(recent);
            Files.setLastModifiedTime(stale, java.nio.file.attribute.FileTime.fromMillis(100));
            InstallEngine.pruneDirectoryChildren(staging, 86_400_000L);
            require(!Files.exists(stale), "stale staging survived");
            require(Files.exists(recent), "recent staging was deleted");
            System.out.println("Retention passed: newest rollback kept, stale staging pruned, unrelated data kept");
        } finally {
            System.clearProperty("bigm.root");
            try (var paths = Files.walk(root)) {
                for (Path p : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
            }
        }
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
