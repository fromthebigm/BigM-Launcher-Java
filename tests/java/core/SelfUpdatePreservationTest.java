package core;

import java.nio.file.Files;
import java.nio.file.Path;

/** Arms the real detached helper; the outer shell verifies after this JVM exits. */
public final class SelfUpdatePreservationTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]), payload = Path.of(args[1]);
        Files.createDirectories(root.resolve("portable-data/profile"));
        Files.createDirectories(root.resolve("Support"));
        Files.writeString(root.resolve("portable-data/profile/cookies.store"), "login-state");
        Files.writeString(root.resolve("portable-data/profile/settings.properties"), "user-settings");
        Files.writeString(root.resolve("Support/cookies.store"), "support-backup");
        Files.writeString(root.resolve("old-marker.txt"), "old");
        Files.writeString(root.resolve("run.sh"), "#!/bin/sh\nexit 0\n");
        root.resolve("run.sh").toFile().setExecutable(true);

        Files.createDirectories(payload.resolve("jdk/Contents/Home/bin"));
        Files.createDirectories(payload.resolve("portable-data/profile"));
        Files.createDirectories(payload.resolve("Support"));
        Files.writeString(payload.resolve("new-marker.txt"), "new");
        Files.writeString(payload.resolve("run.sh"), "#!/bin/sh\nexit 0\n");
        payload.resolve("run.sh").toFile().setExecutable(true);
        Files.writeString(payload.resolve("jdk/Contents/Home/bin/java"), "#!/bin/sh\nexit 0\n");
        payload.resolve("jdk/Contents/Home/bin/java").toFile().setExecutable(true);
        Files.writeString(payload.resolve("portable-data/profile/cookies.store"), "malicious-release-state");
        Files.writeString(payload.resolve("Support/cookies.store"), "malicious-release-backup");

        UpdateManager.stageSelfSwap(payload, root);
        System.out.println("Detached self-update preservation helper armed");
    }
}
