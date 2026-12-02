package org.transgram.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Runs the real resolver against a local HTTP server (plain sockets), no Android classes involved. */
public class ShortLinkResolverTest {
    private ServerSocket server;
    private String base;
    /** "METHOD path" for every request, in order. */
    private final List<String> log = new CopyOnWriteArrayList<>();
    private final List<String> userAgents = new CopyOnWriteArrayList<>();
    private volatile boolean sawCookie;

    @Before public void start() throws IOException {
        server = new ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"));
        base = "http://127.0.0.1:" + server.getLocalPort();
        Thread acceptor = new Thread(() -> {
            while (!server.isClosed()) {
                final Socket socket;
                try {
                    socket = server.accept();
                } catch (IOException e) {
                    return; // closed by stop()
                }
                Thread worker = new Thread(() -> serve(socket));
                worker.setDaemon(true);
                worker.start();
            }
        });
        acceptor.setDaemon(true);
        acceptor.start();
    }

    @After public void stop() throws IOException {
        server.close();
    }

    private void serve(Socket s) {
        try (Socket socket = s) {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.ISO_8859_1));
            String requestLine = in.readLine();
            if (requestLine == null) return;
            String line;
            while ((line = in.readLine()) != null && !line.isEmpty()) {
                String lower = line.toLowerCase(Locale.ROOT);
                if (lower.startsWith("user-agent:")) userAgents.add(line.substring("user-agent:".length()).trim());
                if (lower.startsWith("cookie:")) sawCookie = true;
            }
            String[] parts = requestLine.split(" ");
            String method = parts[0];
            String path = parts[1];
            log.add(method + " " + path);
            String status;
            String location = null;
            if (path.equals("/r1")) {
                status = "302 Found";
                location = "/r2";
            } else if (path.equals("/r2")) {
                status = "301 Moved Permanently";
                location = base + "/final";
            } else if (path.equals("/rel")) {
                status = "302 Found";
                location = "final";
            } else if (path.startsWith("/chain/")) {
                int n = Integer.parseInt(path.substring("/chain/".length()));
                if (n == 0) {
                    status = "200 OK";
                } else {
                    status = "302 Found";
                    location = "/chain/" + (n - 1);
                }
            } else if (path.equals("/loop")) {
                status = "302 Found";
                location = "/loop";
            } else if (path.equals("/nohead")) {
                if (method.equals("HEAD")) {
                    status = "405 Method Not Allowed";
                } else {
                    status = "302 Found";
                    location = "/final";
                }
            } else if (path.equals("/ftp")) {
                status = "302 Found";
                location = "ftp://example.com/x";
            } else if (path.equals("/toslow")) {
                status = "302 Found";
                location = "/slow";
            } else if (path.equals("/head403") || path.equals("/head404")) {
                if (method.equals("HEAD")) {
                    status = path.endsWith("403") ? "403 Forbidden" : "404 Not Found";
                } else {
                    status = "302 Found";
                    location = "/final";
                }
            } else if (path.equals("/toforbidden")) {
                status = "302 Found";
                location = "/forbidden";
            } else if (path.equals("/forbidden")) {
                status = "403 Forbidden";
            } else if (path.equals("/slow")) {
                Thread.sleep(3000);
                status = "302 Found";
                location = "/final";
            } else {
                status = "200 OK";
            }
            StringBuilder response = new StringBuilder("HTTP/1.1 ").append(status).append("\r\n");
            if (location != null) response.append("Location: ").append(location).append("\r\n");
            response.append("Content-Length: 0\r\nConnection: close\r\n\r\n");
            OutputStream out = socket.getOutputStream();
            out.write(response.toString().getBytes(StandardCharsets.ISO_8859_1));
            out.flush();
        } catch (IOException | InterruptedException ignored) {
            // client gave up (timeout tests) or server closed
        }
    }

    private static long soon() {
        return System.currentTimeMillis() + 2000;
    }

    private int requestsTo(String path) {
        int n = 0;
        for (String entry : log) {
            if (entry.endsWith(" " + path)) n++;
        }
        return n;
    }

    @Test public void followsRedirectChain() {
        assertEquals(base + "/final", ShortLinkResolver.resolve(base + "/r1", soon()));
    }

    @Test public void resolvesRelativeLocation() {
        assertEquals(base + "/final", ShortLinkResolver.resolve(base + "/rel", soon()));
    }

    @Test public void fiveRedirectsAreAllowed() {
        assertEquals(base + "/chain/0", ShortLinkResolver.resolve(base + "/chain/5", soon()));
    }

    @Test public void sixRedirectsFail() {
        assertNull(ShortLinkResolver.resolve(base + "/chain/6", soon()));
    }

    @Test public void endlessRedirectsFail() {
        assertNull(ShortLinkResolver.resolve(base + "/loop", soon()));
    }

    @Test public void linkWithoutRedirectIsNotExpanded() {
        assertNull(ShortLinkResolver.resolve(base + "/final", soon()));
    }

    @Test public void headNotAllowedFallsBackToGet() {
        assertEquals(base + "/final", ShortLinkResolver.resolve(base + "/nohead", soon()));
        assertEquals(Arrays.asList("HEAD /nohead", "GET /nohead", "HEAD /final"), log);
    }

    @Test public void nonHttpRedirectFails() {
        assertNull(ShortLinkResolver.resolve(base + "/ftp", soon()));
    }

    @Test public void slowServerTimesOut() {
        long t0 = System.currentTimeMillis();
        assertNull(ShortLinkResolver.resolve(base + "/slow", System.currentTimeMillis() + 500));
        assertTrue(System.currentTimeMillis() - t0 < 2500);
    }

    @Test public void sendsBrowserUserAgentAndNoCookie() {
        ShortLinkResolver.resolve(base + "/r1", soon());
        assertFalse(userAgents.isEmpty());
        for (String ua : userAgents) assertEquals(ShortLinkResolver.USER_AGENT, ua);
        assertFalse(sawCookie);
    }

    @Test public void resolveAllSkipsFailuresAndDuplicates() {
        Map<String, String> map = ShortLinkResolver.resolveAll(Arrays.asList(base + "/r1", base + "/final", base + "/r1"), 2000);
        assertEquals(1, map.size());
        assertEquals(base + "/final", map.get(base + "/r1"));
        assertEquals(1, requestsTo("/r1"));
    }

    @Test public void sharedDeadlineStopsLaterLinks() {
        Map<String, String> map = ShortLinkResolver.resolveAll(Arrays.asList(base + "/slow", base + "/r1"), 500);
        assertTrue(map.isEmpty());
        assertEquals(0, requestsTo("/r1"));
    }

    @Test public void laterHopFailureKeepsWhatWeLearned() {
        long t0 = System.currentTimeMillis();
        assertEquals(base + "/slow", ShortLinkResolver.resolve(base + "/toslow", System.currentTimeMillis() + 800));
        assertTrue(System.currentTimeMillis() - t0 < 2500);
    }

    @Test public void headRefusedFallsBackToGet() {
        assertEquals(base + "/final", ShortLinkResolver.resolve(base + "/head403", soon()));
        assertEquals(base + "/final", ShortLinkResolver.resolve(base + "/head404", soon()));
        assertEquals(Arrays.asList("HEAD /head403", "GET /head403", "HEAD /final", "HEAD /head404", "GET /head404", "HEAD /final"), log);
    }

    @Test public void finalSiteRefusingUsStillCountsAsExpanded() {
        assertEquals(base + "/forbidden", ShortLinkResolver.resolve(base + "/toforbidden", soon()));
    }
}
