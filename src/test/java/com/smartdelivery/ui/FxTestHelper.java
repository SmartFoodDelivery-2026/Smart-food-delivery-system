package com.smartdelivery.ui;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Labeled;
import javafx.scene.control.ScrollPane;
import javafx.stage.Window;
import javafx.util.Duration;
import org.junit.jupiter.api.Assumptions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Shared JavaFX test helper. Starts the JavaFX toolkit once per JVM (using a
 * writable cache directory inside {@code target/} if the default user cache is
 * not writable) and runs UI actions safely on the FX Application Thread.
 */
public final class FxTestHelper {

    private static boolean initialized;
    private static boolean fxAvailable;
    private static String unavailableReason;

    private FxTestHelper() {
    }

    public static synchronized void ensureToolkit() {
        if (initialized) {
            Assumptions.assumeTrue(fxAvailable, () -> unavailableReason);
            return;
        }

        initialized = true;
        configureCacheDir();

        try {
            Platform.startup(() -> Platform.setImplicitExit(false));
            fxAvailable = true;
        } catch (IllegalStateException alreadyStarted) {
            fxAvailable = true;
        } catch (Throwable error) {
            fxAvailable = false;
            unavailableReason = "JavaFX toolkit unavailable: " + error.getMessage();
        }

        Assumptions.assumeTrue(fxAvailable, () -> unavailableReason);
    }

    private static void configureCacheDir() {
        if (System.getProperty("javafx.cachedir") != null) {
            return;
        }

        Path defaultOpenJfx = Path.of(System.getProperty("user.home", "."), ".openjfx", "cache");
        if (isWritableDirectory(defaultOpenJfx)) {
            return;
        }

        Path localCache = Path.of("target", "fx-cache").toAbsolutePath();
        try {
            Files.createDirectories(localCache);
        } catch (IOException ignored) {
            // Fall through; Platform.startup will surface any error if unusable.
        }
        System.setProperty("javafx.cachedir", localCache.toString());
    }

    private static boolean isWritableDirectory(Path dir) {
        try {
            Files.createDirectories(dir);
            Path probe = Files.createTempFile(dir, "fx-probe-", ".tmp");
            Files.deleteIfExists(probe);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void onFx(Runnable action) {
        onFx(() -> {
            action.run();
            return null;
        });
    }

    public static <T> T onFx(Callable<T> action) {
        ensureToolkit();

        if (Platform.isFxApplicationThread()) {
            try {
                return action.call();
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        CompletableFuture<T> future = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                future.complete(action.call());
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });

        try {
            return future.get(20, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new RuntimeException(cause);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Executes a trigger on the FX thread that opens a modal JavaFX {@code Dialog},
     * locates the newly shown {@link DialogPane}, and runs {@code dialogHandler}
     * inside the nested event loop. Always hides the dialog if still showing so
     * tests never hang on failure.
     */
    public static void withDialog(Runnable trigger, Consumer<DialogPane> dialogHandler) {
        onFx(() -> {
            Set<Window> before = new HashSet<>(Window.getWindows());
            AtomicReference<Throwable> handlerError = new AtomicReference<>();
            AtomicInteger attempts = new AtomicInteger(0);

            Runnable[] poll = new Runnable[1];
            poll[0] = () -> {
                DialogPane found = null;
                Window dialogWindow = null;

                for (Window w : new ArrayList<>(Window.getWindows())) {
                    if (!before.contains(w) && w.isShowing()
                            && w.getScene() != null
                            && w.getScene().getRoot() instanceof DialogPane pane) {
                        found = pane;
                        dialogWindow = w;
                        break;
                    }
                }

                if (found != null) {
                    try {
                        dialogHandler.accept(found);
                    } catch (Throwable t) {
                        handlerError.set(t);
                    } finally {
                        if (dialogWindow.isShowing()) {
                            dialogWindow.hide();
                        }
                    }
                    return;
                }

                if (attempts.incrementAndGet() < 50) {
                    PauseTransition wait = new PauseTransition(Duration.millis(15));
                    wait.setOnFinished(e -> poll[0].run());
                    wait.play();
                } else {
                    handlerError.set(new AssertionError("Expected modal DialogPane did not appear"));
                }
            };

            Platform.runLater(poll[0]);
            trigger.run();

            if (handlerError.get() != null) {
                Throwable err = handlerError.get();
                if (err instanceof RuntimeException runtime) {
                    throw runtime;
                }
                if (err instanceof Error error) {
                    throw error;
                }
                throw new RuntimeException(err);
            }
        });
    }

    public static <T extends Node> List<T> findAll(Node root, Class<T> type) {
        List<T> found = new ArrayList<>();
        collect(root, type, found);
        return found;
    }

    private static <T extends Node> void collect(Node node, Class<T> type, List<T> found) {
        if (node == null) {
            return;
        }
        if (type.isInstance(node)) {
            found.add(type.cast(node));
        }
        if (node instanceof ScrollPane scroll && scroll.getContent() != null) {
            collect(scroll.getContent(), type, found);
        } else if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                collect(child, type, found);
            }
        }
    }

    public static ButtonBase findButton(Node root, String exactText) {
        return findAll(root, ButtonBase.class).stream()
                .filter(b -> exactText.equals(b.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Button not found: " + exactText));
    }

    public static Labeled findLabelContaining(Node root, String text) {
        return findAll(root, Labeled.class).stream()
                .filter(l -> l.getText() != null && l.getText().contains(text))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Label containing '" + text + "' not found"));
    }
}
