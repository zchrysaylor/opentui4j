package io.github.zchrysaylor.opentui4j.term;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Installs JVM signal handlers through {@code sun.misc.Signal}, found reflectively so the backend still loads where
 * that class is missing or a signal is reserved. A signal that cannot be watched is skipped; {@link #installed()} says
 * which ones are.
 */
final class SignalWatcher implements AutoCloseable {
    private record Previous(Object signal, Object handler) {}

    private final List<Previous> previous = new ArrayList<>();
    private final EnumSet<SignalKind> installed = EnumSet.noneOf(SignalKind.class);
    private final Method handle;

    private SignalWatcher(Method handle) {
        this.handle = handle;
    }

    /** Watches the given signals, calling {@code onSignal} from the JVM's signal thread. Never throws. */
    static SignalWatcher install(Set<SignalKind> kinds, Consumer<SignalKind> onSignal) {
        Class<?> signalClass;
        Class<?> handlerClass;
        Method handle;
        Constructor<?> constructor;
        try {
            signalClass = Class.forName("sun.misc.Signal");
            handlerClass = Class.forName("sun.misc.SignalHandler");
            handle = signalClass.getMethod("handle", signalClass, handlerClass);
            constructor = signalClass.getConstructor(String.class);
        } catch (ReflectiveOperationException | LinkageError | SecurityException unavailable) {
            return new SignalWatcher(null);
        }
        SignalWatcher watcher = new SignalWatcher(handle);
        for (SignalKind kind : kinds) {
            try {
                Object signal = constructor.newInstance(kind.signalName());
                InvocationHandler invocation = (proxy, method, arguments) -> switch (method.getName()) {
                    case "handle" -> {
                        onSignal.accept(kind);
                        yield null;
                    }
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == arguments[0];
                    case "toString" -> "opentui4j SignalHandler[" + kind + "]";
                    default -> null;
                };
                Object handler = Proxy.newProxyInstance(
                        SignalWatcher.class.getClassLoader(), new Class<?>[] {handlerClass}, invocation);
                Object old = handle.invoke(null, signal, handler);
                watcher.previous.add(new Previous(signal, old));
                watcher.installed.add(kind);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError skipped) {
                // Reserved by the VM (for example with -Xrs) or unknown on this OS: fall back to polling.
            }
        }
        return watcher;
    }

    Set<SignalKind> installed() {
        return EnumSet.copyOf(installed);
    }

    boolean watches(SignalKind kind) {
        return installed.contains(kind);
    }

    /** Puts the previous handlers back, newest first. */
    @Override
    public void close() {
        for (int index = previous.size() - 1; index >= 0; index--) {
            Previous entry = previous.get(index);
            try {
                handle.invoke(null, entry.signal(), entry.handler());
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Nothing to restore to.
            }
        }
        previous.clear();
        installed.clear();
    }
}
