package io.github.mcnaberius.tools;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Exposes a {@link PluginTool} to MCAgents as an
 * {@code io.github.mcpaimon.mcagents.tools.AITool}, without compiling against
 * MCAgents.
 * <p>
 * The {@code AITool} interface is loaded by name from the MCAgents plugin's own
 * classloader, and a {@link Proxy} implementing it forwards each call to the
 * local tool. The {@code AIAccount} argument of {@code execute} is read through
 * its {@code accountType()} and {@code accountUuid()} record accessors and
 * passed on as a {@link ToolCaller}.
 * </p>
 */
public final class MCAgentsToolAdapter {

    /**
     * The MCAgents tool interface, bound by name.
     */
    public static final String AI_TOOL_CLASS = "io.github.mcpaimon.mcagents.tools.AITool";

    private MCAgentsToolAdapter() {
    }

    /**
     * Loads the MCAgents {@code AITool} interface from a classloader.
     *
     * @param loader the MCAgents plugin's classloader
     * @return the interface
     * @throws ClassNotFoundException when the loader does not carry it
     * @throws IllegalStateException  when the class found is not an interface
     */
    public static Class<?> aiToolInterface(ClassLoader loader) throws ClassNotFoundException {
        Class<?> type = Class.forName(AI_TOOL_CLASS, false, loader);
        if (!type.isInterface()) {
            throw new IllegalStateException(AI_TOOL_CLASS + " is not an interface");
        }
        return type;
    }

    /**
     * Builds an {@code AITool} proxy for one tool.
     *
     * @param loader the MCAgents plugin's classloader
     * @param tool   the tool to expose
     * @return an object implementing MCAgents' {@code AITool}
     * @throws ClassNotFoundException when the loader does not carry {@code AITool}
     */
    public static Object adapt(ClassLoader loader, PluginTool tool) throws ClassNotFoundException {
        Objects.requireNonNull(tool, "tool");
        Class<?> aiTool = aiToolInterface(loader);
        return Proxy.newProxyInstance(aiTool.getClassLoader(), new Class<?>[]{aiTool}, new Handler(tool));
    }

    /**
     * Reads an MCAgents {@code AIAccount} into a {@link ToolCaller}. Anything
     * unreadable becomes an empty caller, which every tool rejects.
     *
     * @param account the {@code AIAccount}, or {@code null}
     * @return the caller, never {@code null}
     */
    public static ToolCaller callerOf(Object account) {
        if (account == null) {
            return new ToolCaller(null, null);
        }
        return new ToolCaller(readString(account, "accountType"), readString(account, "accountUuid"));
    }

    private static String readString(Object target, String accessor) {
        try {
            Object value = target.getClass().getMethod(accessor).invoke(target);
            return value == null ? null : value.toString();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /**
     * Forwards {@code AITool} calls to the local tool.
     */
    private static final class Handler implements InvocationHandler {

        private final PluginTool tool;

        Handler(PluginTool tool) {
            this.tool = tool;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String name = method.getName();
            int arity = args == null ? 0 : args.length;

            if (method.getDeclaringClass() == Object.class) {
                return switch (name) {
                    case "equals" -> arity == 1 && proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> "MCMembership tool " + tool.getName();
                    default -> throw new UnsupportedOperationException(name);
                };
            }

            return switch (name) {
                case "getName" -> tool.getName();
                case "getDescription" -> tool.getDescription();
                case "getParametersJsonSchema" -> tool.getParametersJsonSchema();
                case "getPermission" -> tool.getPermission();
                case "getCategories" -> List.copyOf(tool.getCategories());
                case "execute" -> execute(arity > 0 ? args[0] : null, arity > 1 ? args[1] : null);
                default -> {
                    // A method added to AITool after this release: honour a
                    // default implementation if it has one, otherwise refuse.
                    if (method.isDefault()) {
                        yield InvocationHandler.invokeDefault(proxy, method, args);
                    }
                    throw new UnsupportedOperationException(
                            "MCMembership tools do not implement AITool." + name);
                }
            };
        }

        @SuppressWarnings("unchecked")
        private CompletableFuture<String> execute(Object arguments, Object account) {
            Map<String, Object> args = arguments instanceof Map<?, ?> map
                    ? (Map<String, Object>) map
                    : Map.of();
            try {
                CompletableFuture<String> result = tool.execute(args, callerOf(account));
                return result == null
                        ? CompletableFuture.completedFuture(AbstractMembershipTool.LOOKUP_FAILED)
                        : result;
            } catch (RuntimeException e) {
                return CompletableFuture.completedFuture(AbstractMembershipTool.LOOKUP_FAILED);
            }
        }
    }

    /**
     * Unwraps a reflective failure for logging.
     *
     * @param failure the failure
     * @return the underlying cause where there is one
     */
    public static Throwable rootCause(Throwable failure) {
        return failure instanceof InvocationTargetException ite && ite.getCause() != null
                ? ite.getCause()
                : failure;
    }
}
