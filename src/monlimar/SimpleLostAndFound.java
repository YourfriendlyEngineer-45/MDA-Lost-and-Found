package monlimar;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SimpleLostAndFound {
    public static List<Item> sharedItems = new ArrayList<>();

    static {
        sharedItems.add(new Item(1, "Aquaflask", "Personal Belongings", "Blue bottle with name tag Mike", "2026-11-18", false, "AQUAFLASK"));
        sharedItems.add(new Item(2, "Scientific Calculator", "Electronics", "Black Casio near JHS building", "2026-11-19", true, "CALCULATOR"));
        sharedItems.get(1).claimedBy = "Juan";
    }

    public static void main(String[] args) throws Exception {
        int port = 8000;
        String envPort = System.getenv("PORT");
        if (envPort != null) {
            try { port = Integer.parseInt(envPort); } catch (Exception ignored) { }
        }
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", SimpleLostAndFound::handleStatic);
        server.createContext("/api/items", SimpleLostAndFound::handleItems);
        server.createContext("/api/login", SimpleLostAndFound::handleLogin);
        server.createContext("/api/add", SimpleLostAndFound::handleAdd);
        server.createContext("/api/claim", SimpleLostAndFound::handleClaim);
        server.createContext("/cron", SimpleLostAndFound::handleCron);
        server.setExecutor(null);
        server.start();
        System.out.println("Monlimar Lost and Found running at http://localhost:" + port);
    }

    static void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        Path file = Paths.get("WebContent" + path);
        if (!Files.exists(file) || Files.isDirectory(file)) {
            send(ex, 404, "Not Found", "text/plain");
            return;
        }
        byte[] bytes = Files.readAllBytes(file);
        String ct = "text/html";
        if (path.endsWith(".css")) ct = "text/css";
        if (path.endsWith(".js")) ct = "application/javascript";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) ct = "image/jpeg";
        if (path.endsWith(".png")) ct = "image/png";
        sendBytes(ex, 200, bytes, ct);
    }

    static void handleCron(HttpExchange ex) throws IOException {
        send(ex, 200, "OK", "text/plain");
    }

    static void handleItems(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        if (!method.equalsIgnoreCase("GET") && !method.equalsIgnoreCase("HEAD")) {
            send(ex, 405, "Method Not Allowed", "text/plain");
            return;
        }
        List<Item> sorted = new ArrayList<>(sharedItems);
        sorted.sort((a, b) -> {
            if (a.claimed != b.claimed) return a.claimed ? 1 : -1;
            return b.dateFound.compareTo(a.dateFound);
        });
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < sorted.size(); i++) {
            Item it = sorted.get(i);
            if (i > 0) sb.append(',');
            sb.append('{')
                .append("\"id\":").append(it.id).append(',')
                .append("\"name\":\"").append(esc(it.name)).append("\",")
                .append("\"category\":\"").append(esc(it.category)).append("\",")
                .append("\"desc\":\"").append(esc(it.description)).append("\",")
                .append("\"date\":\"").append(esc(it.dateFound)).append("\",")
                .append("\"time\":\"").append(esc(it.timeObserved)).append("\",")
                .append("\"timeObserved\":\"").append(esc(it.timeObserved)).append("\",")
                .append("\"location\":\"").append(esc(it.exactLocation)).append("\",")
                .append("\"exactLocation\":\"").append(esc(it.exactLocation)).append("\",")
                .append("\"claimed\":").append(it.claimed).append(',')
                .append("\"claimedBy\":\"").append(esc(it.claimedBy)).append("\",")
                .append("\"claimantRole\":\"").append(esc(it.claimantRole)).append("\",")
                .append("\"claimantId\":\"").append(esc(it.claimantId)).append("\",")
                .append("\"photo\":\"").append(esc(it.imageData)).append("\",")
                .append("\"imageData\":\"").append(esc(it.imageData)).append("\"")
                .append('}');
        }
        sb.append(']');
        send(ex, 200, sb.toString(), "application/json");
    }

    static void handleLogin(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equalsIgnoreCase("POST")) {
            send(ex, 405, "Method Not Allowed", "text/plain");
            return;
        }
        Map<String, String> p = parseBody(ex);
        String name = p.getOrDefault("name", "").trim();
        String id = p.getOrDefault("id", p.getOrDefault("studentId", "")).trim();
        String role = p.getOrDefault("role", "").trim();
        if (name.isEmpty() || id.isEmpty()) { send(ex, 400, error("Name and ID required"), "application/json"); return; }
        if (!name.matches("[A-Za-z ]+")) { send(ex, 400, error("Name can't have numbers"), "application/json"); return; }
        if (!id.matches("[0-9]+")) { send(ex, 400, error("ID can't have letters"), "application/json"); return; }
        if (!role.equals("Student") && !role.equals("Employee")) { send(ex, 400, error("Invalid role"), "application/json"); return; }
        send(ex, 200, "{\"ok\":true}", "application/json");
    }

    static void handleAdd(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equalsIgnoreCase("POST")) {
            send(ex, 405, "Method Not Allowed", "text/plain");
            return;
        }
        Map<String, String> p = parseBody(ex);
        if (!p.getOrDefault("role", "").trim().equals("Employee")) {
            send(ex, 403, error("Only Employee can add item"), "application/json");
            return;
        }
        String name = p.getOrDefault("name", "").trim();
        String category = p.getOrDefault("category", "").trim();
        String desc = p.getOrDefault("desc", p.getOrDefault("description", "")).trim();
        String date = p.getOrDefault("date", p.getOrDefault("dateFound", "")).trim();
        String time = p.getOrDefault("time", p.getOrDefault("timeObserved", "")).trim();
        String location = p.getOrDefault("location", p.getOrDefault("exactLocation", "")).trim();
        String imageData = p.getOrDefault("imageData", p.getOrDefault("photo", "")).trim();
        if (name.isEmpty()) { send(ex, 400, error("Name required"), "application/json"); return; }
        if (!name.matches("[A-Za-z0-9 /.()#-]+")) { send(ex, 400, error("Item Name may contain only letters, numbers, spaces, - / . ( ) #"), "application/json"); return; }
        if (desc.isEmpty()) { send(ex, 400, error("Description required"), "application/json"); return; }
        if (date.isEmpty()) { send(ex, 400, error("Date Found required"), "application/json"); return; }
        if (category.isEmpty()) category = "Personal Belongings";
        if (!category.equals("Personal Belongings") && !category.equals("Electronics") && !category.equals("School Supplies")) {
            send(ex, 400, error("Invalid category"), "application/json");
            return;
        }
        try {
            if (LocalDate.parse(date).isAfter(LocalDate.now())) {
                send(ex, 400, error("Date Found cannot be in the future"), "application/json");
                return;
            }
        } catch (Exception e) {
            send(ex, 400, error("Invalid date"), "application/json");
            return;
        }
        if (!time.isEmpty() && !time.matches("([01][0-9]|2[0-3]):[0-5][0-9]")) {
            send(ex, 400, error("Invalid time"), "application/json");
            return;
        }
        if (!imageData.isEmpty() && !imageData.equals(name.toUpperCase())) {
            if (!imageData.startsWith("data:image/")) { send(ex, 400, error("Only image files allowed"), "application/json"); return; }
            int comma = imageData.indexOf(',');
            if (comma < 0 || !imageData.substring(0, comma).contains(";base64")) { send(ex, 400, error("Invalid image data"), "application/json"); return; }
            try {
                byte[] decoded = Base64.getDecoder().decode(imageData.substring(comma + 1).trim());
                if (decoded.length > 2 * 1024 * 1024 || imageData.length() > 2800000) {
                    send(ex, 400, error("Image too big. Max 2MB."), "application/json");
                    return;
                }
            } catch (IllegalArgumentException e) {
                send(ex, 400, error("Invalid image data"), "application/json");
                return;
            }
        }
        if (imageData.isEmpty()) imageData = name.toUpperCase();
        int id = sharedItems.stream().mapToInt(i -> i.id).max().orElse(0) + 1;
        Item it = new Item(id, name, category, desc, date, false, imageData);
        it.timeObserved = time;
        it.timeFound = time;
        it.exactLocation = location;
        synchronized (sharedItems) { sharedItems.add(0, it); }
        send(ex, 200, "{\"ok\":true,\"id\":" + id + "}", "application/json");
    }

    static void handleClaim(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equalsIgnoreCase("POST")) {
            send(ex, 405, "Method Not Allowed", "text/plain");
            return;
        }
        Map<String, String> p = parseBody(ex);
        String idStr = p.getOrDefault("id", "").trim();
        String claimant = p.getOrDefault("claimedBy", p.getOrDefault("name", "")).trim();
        String claimantId = p.getOrDefault("claimantId", p.getOrDefault("studentId", "")).trim();
        String claimantRole = p.getOrDefault("claimantRole", p.getOrDefault("role", "")).trim();
        if (idStr.isEmpty() || !idStr.matches("[0-9]+")) { send(ex, 400, error("Invalid item ID"), "application/json"); return; }
        if (claimant.isEmpty() || !claimant.matches("[A-Za-z ]+")) { send(ex, 400, error("Enter a valid claimant name"), "application/json"); return; }
        if (!claimantId.matches("[0-9]+")) { send(ex, 400, error("Enter a valid Student/Employee ID"), "application/json"); return; }
        if (!claimantRole.equals("Student") && !claimantRole.equals("Employee")) { send(ex, 400, error("Choose Student or Employee"), "application/json"); return; }
        int id = Integer.parseInt(idStr);
        synchronized (sharedItems) {
            for (Item it : sharedItems) {
                if (it.id == id) {
                    it.claimed = true;
                    it.claimedBy = claimant;
                    it.claimantId = claimantId;
                    it.claimantRole = claimantRole;
                    send(ex, 200, "{\"ok\":true}", "application/json");
                    return;
                }
            }
        }
        send(ex, 404, error("Item not found"), "application/json");
    }

    static Map<String, String> parseBody(HttpExchange ex) throws IOException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).trim();
        Map<String, String> map = new HashMap<>();
        if (body.startsWith("{") && body.endsWith("}")) {
            String inner = body.substring(1, body.length() - 1);
            List<String> parts = new ArrayList<>();
            StringBuilder cur = new StringBuilder();
            boolean inQuote = false;
            boolean escaped = false;
            for (int i = 0; i < inner.length(); i++) {
                char c = inner.charAt(i);
                if (escaped) { cur.append(c); escaped = false; continue; }
                if (c == '\\') { cur.append(c); escaped = true; continue; }
                if (c == '"') inQuote = !inQuote;
                if (c == ',' && !inQuote) { parts.add(cur.toString()); cur.setLength(0); }
                else cur.append(c);
            }
            if (cur.length() > 0) parts.add(cur.toString());
            for (String part : parts) {
                int colon = part.indexOf(':');
                if (colon < 0) continue;
                String key = unquote(part.substring(0, colon).trim());
                String value = unquote(part.substring(colon + 1).trim());
                map.put(key, value);
            }
            return map;
        }
        for (String part : body.split("&")) {
            String[] kv = part.split("=", 2);
            if (kv.length == 2) map.put(URLDecoder.decode(kv[0], "UTF-8"), URLDecoder.decode(kv[1], "UTF-8"));
        }
        return map;
    }

    static String unquote(String value) {
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }
        return value.replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", " ").replace("\\r", " ");
    }

    static String error(String message) {
        return "{\"error\":\"" + esc(message) + "\"}";
    }

    static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ");
    }

    static void send(HttpExchange ex, int code, String text, String ct) throws IOException {
        byte[] b = text.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", ct + "; charset=UTF-8");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        if (ex.getRequestMethod().equalsIgnoreCase("HEAD")) {
            ex.getResponseHeaders().set("Content-Length", Integer.toString(b.length));
            ex.sendResponseHeaders(code, -1);
            ex.getResponseBody().close();
            return;
        }
        ex.sendResponseHeaders(code, b.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(b); }
    }

    static void sendBytes(HttpExchange ex, int code, byte[] b, String ct) throws IOException {
        ex.getResponseHeaders().set("Content-Type", ct);
        if (ex.getRequestMethod().equalsIgnoreCase("HEAD")) {
            ex.getResponseHeaders().set("Content-Length", Integer.toString(b.length));
            ex.sendResponseHeaders(code, -1);
            ex.getResponseBody().close();
            return;
        }
        ex.sendResponseHeaders(code, b.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(b); }
    }
}
