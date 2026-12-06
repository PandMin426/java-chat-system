package com.chatapp.admin;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TabPane;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/** JavaFX start-up, FX-thread execution and view listing shared by the admin tests. */
final class FxTestSupport {

    private static boolean started;

    private FxTestSupport() {
    }

    static synchronized void startToolkit() {
        if (!started) {
            Locale.setDefault(AdminNavigator.LOCALE);
            Platform.startup(() -> { });
            Platform.setImplicitExit(false);
            started = true;
        }
    }

    static <T> T onFx(Callable<T> task) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(task.call());
            } catch (Throwable t) {
                result.completeExceptionally(t);
            }
        });
        return result.get(30, TimeUnit.SECONDS);
    }

    /** Polls {@code condition} on the FX thread until it holds (database calls answer asynchronously). */
    static void waitUntil(String what, Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (!onFx(condition)) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("timed out waiting for: " + what);
            }
            Thread.sleep(50);
        }
    }

    /** Every node under {@code node}, also inside ScrollPane and Tab content (no skins exist on a scene never shown). */
    static List<Node> nodes(Node node) {
        List<Node> out = new ArrayList<>();
        collect(node, out);
        return out;
    }

    private static void collect(Node node, List<Node> out) {
        out.add(node);
        if (node instanceof ScrollPane scroll && scroll.getContent() != null) {
            collect(scroll.getContent(), out);
        }
        if (node instanceof TabPane tabs) {
            tabs.getTabs().stream().filter(t -> t.getContent() != null).forEach(t -> collect(t.getContent(), out));
        }
        if (node instanceof Parent parent && !(node instanceof XYChart<?, ?>)) {
            parent.getChildrenUnmodifiable().forEach(child -> collect(child, out));
        }
    }

    /** FXML names (without extension) found in the compiled view folder. */
    static List<String> viewNames() throws Exception {
        Path dir = Path.of(AdminNavigator.class.getResource(AdminNavigator.VIEW_DIR).toURI());
        try (Stream<Path> files = Files.list(dir)) {
            return files.map(p -> p.getFileName().toString())
                    .filter(name -> name.endsWith(".fxml"))
                    .map(name -> name.substring(0, name.length() - ".fxml".length()))
                    .sorted()
                    .toList();
        }
    }
}
