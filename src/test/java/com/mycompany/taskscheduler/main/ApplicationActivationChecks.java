package com.mycompany.taskscheduler.main;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ApplicationActivationChecks {
    public static void main(String[] args) throws Exception {
        if (args.length > 0) {
            try (var activation = ApplicationActivation.acquire(Path.of(args[0]))) {
                if (activation != null) throw new AssertionError("Second launch became the owner");
            }
            return;
        }
        Path directory = Files.createTempDirectory("scheduler-activation-check-");
        try {
            try (var owner = ApplicationActivation.acquire(directory)) {
                if (owner == null) throw new AssertionError("First launch must be the owner");
                var javaExecutable = Path.of(System.getProperty("java.home"), "bin", "java").toString();
                var testClasses = Path.of(ApplicationActivationChecks.class.getProtectionDomain()
                        .getCodeSource().getLocation().toURI());
                var appClasses = Path.of(ApplicationActivation.class.getProtectionDomain()
                        .getCodeSource().getLocation().toURI());
                var classPath = testClasses + java.io.File.pathSeparator + appClasses;
                var child = new ProcessBuilder(javaExecutable, "-cp", classPath,
                        ApplicationActivationChecks.class.getName(), directory.toString()).inheritIO().start();
                if (child.waitFor() != 0 || !Files.exists(directory.resolve("show-window.request")))
                    throw new AssertionError("Second launch must request window activation");
            }
            try (var owner = ApplicationActivation.acquire(directory)) {
                if (owner == null) throw new AssertionError("Lock must be released on exit");
            }
        } finally {
            Files.deleteIfExists(directory.resolve("show-window.request"));
            Files.deleteIfExists(directory.resolve("instance.lock"));
            Files.deleteIfExists(directory);
        }
    }
}
