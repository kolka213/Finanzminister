package de.schwabe.finanzminister.mcp;

import de.schwabe.finanzminister.common.ApplicationException;
import io.quarkiverse.mcp.server.ToolCallException;
import jakarta.annotation.Priority;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;

/**
 * Maps an {@link ApplicationException} to a {@link ToolCallException} with the error code's message, so the client
 * reads e.g. "Transaction not found" instead of a protocol error or a class name.
 */
@McpToolErrors
@Interceptor
@Priority(Interceptor.Priority.APPLICATION)
public class McpToolErrorsInterceptor {

    @AroundInvoke
    Object mapErrors(final InvocationContext context) throws Exception {
        try {
            return context.proceed();
        } catch (final ApplicationException e) {
            throw new ToolCallException(e.getMessage(), e);
        }
    }
}
