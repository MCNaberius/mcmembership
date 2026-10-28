package io.github.mcnaberius.bukkit.identity;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Reports a broken MCIdentity integration once, at warning level, and stays
 * quiet afterwards, so a persistent problem does not flood the console on
 * every lookup or event.
 */
final class LookupFailureLog {

    private final Logger logger;

    /**
     * Whether a failure has already been logged.
     */
    private volatile boolean logged;

    /**
     * @param logger the plugin logger the warning goes to
     */
    LookupFailureLog(Logger logger) {
        this.logger = logger;
    }

    /**
     * Logs the first failure at warning level and stays quiet afterwards.
     *
     * @param error the failure to report
     */
    void report(Throwable error) {
        if (logged) {
            return;
        }
        logged = true;
        logger.log(Level.WARNING, "Failed to read identity state from " + MCIdentityBridge.CORE_PLUGIN_NAME
                + ". Identity memberships will not resolve until this is fixed. "
                + "This message is logged once.", error);
    }
}
