package org.example.premierleague.client;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ClientConfig {

    private static final String DEFAULT_HOST = "127.0.0.1";
    private static final int DEFAULT_PORT = 5050;

    private static String host;
    private static int port;
    private static boolean loaded;

    public static String getHost() {
        ensureLoaded();
        return host;
    }

    public static int getPort() {
        ensureLoaded();
        return port;
    }

    private static void ensureLoaded() {
        if (loaded) return;
        try (InputStream is = ClientConfig.class.getResourceAsStream("/client.properties")) {
            if (is != null) {
                Properties p = new Properties();
                p.load(is);
                host = p.getProperty("server.host", DEFAULT_HOST).trim();
                port = Integer.parseInt(p.getProperty("server.port", String.valueOf(DEFAULT_PORT)).trim());
            } else {
                host = DEFAULT_HOST;
                port = DEFAULT_PORT;
            }
        } catch (IOException | NumberFormatException e) {
            host = DEFAULT_HOST;
            port = DEFAULT_PORT;
        }
        loaded = true;
    }
}
