package merchmatch;
import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

/** Starts a small web server. The HTML/JS frontend calls these /api routes. */
public class Main {
    static MerchStore store = new MerchStore("data");

    public static void main(String[] args) throws IOException {
        // Hosting services such as Render give the port in the PORT variable; on your laptop it is 8080.
        String envPort = System.getenv("PORT");
        int port = (envPort == null || envPort.isBlank()) ? 8080 : Integer.parseInt(envPort);
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/", Main::api);
        server.createContext("/", Main::staticFile);
        server.start();
        System.out.println("MerchMatch running at http://localhost:" + port);
    }
    static String param(String raw, String key) {
        if (raw == null) return "";
        for (String pair : raw.split("&")) { String[] kv = pair.split("=", 2);
            if (kv[0].equals(key) && kv.length == 2) return URLDecoder.decode(kv[1], StandardCharsets.UTF_8); }
        return "";
    }
    static int num(String s) throws InvalidInputException {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { throw new InvalidInputException("'" + s + "' is not a valid number."); }
    }
    static void api(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath(), qs = ex.getRequestURI().getRawQuery();
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String p = ex.getRequestMethod().equals("POST") ? body : qs;
        int status = 200; String json;
        try {
            switch (path) {
                case "/api/groups" -> json = store.searchJson(param(p, "q"), param(p, "category").isEmpty() ? "All" : param(p, "category"));
                case "/api/group" -> json = store.groupJson(store.findGroup(num(param(p, "id"))));
                case "/api/join" -> json = msg(store.join(num(param(p, "id")), num(param(p, "slot")), param(p, "name")));
                case "/api/leave" -> json = msg(store.leave(num(param(p, "id")), num(param(p, "slot")), param(p, "name")));
                case "/api/orders" -> json = store.ordersJson(param(p, "name"));
                case "/api/coordinators" -> json = store.coordinatorsJson();
                case "/api/hold" -> { Hold h = store.addHold(num(param(p, "coordinatorId")), param(p, "buyer"), param(p, "item"));
                                      json = "{\"holdUntil\":" + MerchStore.q(h.getHoldUntil()) + "}"; }
                case "/api/holds" -> json = store.holdsJson(param(p, "buyer"));
                case "/api/ai" -> json = msg(AiHelper.suggest(param(p, "wish"), store));
                default -> throw new NotFoundException("Unknown request " + path);
            }
        } catch (MerchException e) { status = 400; json = msg(e.getMessage()); }
        send(ex, status, "application/json", json.replace("\n", "\\n").getBytes(StandardCharsets.UTF_8));
    }
    static String msg(String m) { return "{\"message\":" + MerchStore.q(m) + "}"; }
    static void staticFile(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath(); if (path.equals("/")) path = "/index.html";
        Path f = Paths.get("web", path).normalize();
        if (!f.startsWith("web") || !Files.exists(f)) { send(ex, 404, "text/plain", "Not found".getBytes()); return; }
        String p = path.toLowerCase();
        String type = p.endsWith(".css") ? "text/css; charset=utf-8" : p.endsWith(".js") ? "text/javascript; charset=utf-8"
            : p.endsWith(".png") ? "image/png" : p.endsWith(".webp") ? "image/webp" : p.endsWith(".avif") ? "image/avif"
            : (p.endsWith(".jpg") || p.endsWith(".jpeg")) ? "image/jpeg" : "text/html; charset=utf-8";
        send(ex, 200, type, Files.readAllBytes(f));
    }
    static void send(HttpExchange ex, int status, String type, byte[] data) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(status, data.length);
        try (OutputStream o = ex.getResponseBody()) { o.write(data); }
    }
}
