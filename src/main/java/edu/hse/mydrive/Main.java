package edu.hse.mydrive;

import edu.hse.mydrive.client.ClientMain;
import edu.hse.mydrive.server.ServerMain;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.out.println("Usage:");
            System.out.println("  server <server-config.properties>");
            System.out.println("  client <client-config.properties>");
            return;
        }
        String mode = args[0];
        if ("server".equalsIgnoreCase(mode)) {
            ServerMain.run(args.length > 1 ? args[1] : "server.properties");
        } else if ("client".equalsIgnoreCase(mode)) {
            ClientMain.run(args.length > 1 ? args[1] : "client.properties");
        } else {
            throw new IllegalArgumentException("Unknown mode: " + mode);
        }
    }
}
