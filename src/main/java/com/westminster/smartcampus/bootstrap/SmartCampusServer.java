package com.westminster.smartcampus.bootstrap;

import java.io.IOException;
import java.net.URI;

import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;

import com.westminster.smartcampus.api.SmartCampusApplication;

public final class SmartCampusServer {
    private static final URI BASE_URI = URI.create(
        System.getProperty("smartcampus.baseUri", "http://0.0.0.0:8080/api/v1/")
    );

    private SmartCampusServer() {
    }

    public static HttpServer startServer() {
        return GrizzlyHttpServerFactory.createHttpServer(BASE_URI, new SmartCampusApplication());
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        HttpServer server = startServer();
        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdownNow));

        System.out.println("Smart Campus API running at " + BASE_URI);
        System.out.println("Press Ctrl+C to stop the server.");

        Thread.currentThread().join();
    }
}

