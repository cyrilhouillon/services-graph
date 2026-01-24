package com.servicesgraph.cli;

import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

/**
 * Listener that prints the server startup message when the web server is actually ready.
 *
 * <p>This ensures the "Server running at..." message is only displayed after
 * the server is accepting connections, not before.</p>
 */
@Component
public class ServerStartupListener implements ApplicationListener<WebServerInitializedEvent> {

    @Override
    public void onApplicationEvent(WebServerInitializedEvent event) {
        int port = event.getWebServer().getPort();
        System.out.println("Server running at http://localhost:" + port);
        System.out.println("Press Ctrl+C to stop.");
    }
}
