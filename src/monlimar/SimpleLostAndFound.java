package monlimar;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
public class SimpleLostAndFound {
    public static List<Item> sharedItems = new ArrayList<>();
    static {
        sharedItems.add(new Item(1, "Aquaflask", "Personal Belongings", "Blue bottle with name tag Mike", "2026-11-18", false, "AQUAFLASK"));
        sharedItems.add(new Item(2, "Scientific Calculator", "Electronics", "Black Casio near JHS building", "2026-11-19", true, "CALCULATOR"));
    }
    public static void main(String[] args) throws Exception {
        int port = 8000;
        String envPort = System.getenv("PORT");
        if (envPort != null) { try { port = Integer.parseInt(envPort); } catch (Exception e) {} }
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", SimpleLostAndFound::handleStatic);
        server.createContext("/api/items", SimpleLostAndFound::handleItems);
        server.createContext("/api/login", SimpleLostAndFound::handleLogin);
        server.createContext("/api/add", SimpleLostAndFound::handleAdd);
        server.createContext("/api/claim", SimpleLostAndFound::handleClaim);
        server.setExecutor(null);
        server.start();
        System.out.println("Monlimar Lost and Found running at http://localhost:" + port);
    }
    static void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        Path file = Paths.get("WebContent" + path);
        if (!Files.exists(file)) { send(ex, 404, "Not Found", "text/plain"); return; }
        byte[] bytes = Files.readAllBytes(file);
        String ct = "text/html";
        if (path.endsWith(".css")) ct = "text/css";
        if (path.endsWith(".js")) ct = "application/javascript";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) ct = "image/jpeg";
        if (path.endsWith(".png")) ct = "image/png";
        sendBytes(ex, 200, bytes, ct);
    }
    static void handleItems(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        if (!method.equalsIgnoreCase("GET") && !method.equalsIgnoreCase("HEAD")) { send(ex, 405, "Method Not Allowed", "text/plain"); return; }
        List<Item> sorted = new ArrayList<>(sharedItems);
        sorted.sort((a, b) -> { if (a.claimed != b.claimed) return a.claimed ? 1 : -1; return b.dateFound.compareTo(a.dateFound); });
        StringBuilder sb = new StringBuilder(); sb.append("[");
        for (int i = 0; i < sorted.size(); i++) {
            Item it = sorted.get(i);
            if (i > 0) sb.append(",");
            sb.append("{");
            sb.append("\"id\":").append(it.id).append(",");
            sb.append("\"name\":\"").append(esc(it.name)).append("\",");
            sb.append("\"category\":\"").append(esc(it.category)).append("\",");
            sb.append("\"desc\":\"").append(esc(it.description)).append("\",");
            sb.append("\"date\":\"").append(esc(it.dateFound)).append("\",");
            sb.append("\"claimed\":").append(it.claimed).append(",");
            sb.append("\"photo\":\"").append(esc(it.imageData)).append("\",");
            sb.append("\"imageData\":\"").append(esc(it.imageData)).append("\"");
            sb.append("}");
        }
        sb.append("]");
        send(ex, 200, sb.toString(), "application/json");
    }
    static void handleLogin(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equalsIgnoreCase("POST")) { send(ex, 405, "Method Not Allowed", "text/plain"); return; }
        Map<String, String> p = parseBody(ex);
        String name = p.getOrDefault("name", "").trim();
        String id = p.getOrDefault("id", p.getOrDefault("studentId", "")).trim();
        String role = p.getOrDefault("role", "").trim();
        if (name.isEmpty() || id.isEmpty()) { send(ex, 400, "{\"error\":\"Name and ID required\"}", "application/json"); return; }
        if (!name.matches("[A-Za-z ]+")) { send(ex, 400, "{\"error\":\"Name can't have numbers\"}", "application/json"); return; }
        if (!id.matches("[0-9]+")) { send(ex, 400, "{\"error\":\"ID can't have letters\"}", "application/json"); return; }
        if (!role.equals("Student") && !role.equals("Employee")) { send(ex, 400, "{\"error\":\"Invalid role\"}", "application/json"); return; }
        send(ex, 200, "{\"ok\":true}", "application/json");
    }
    static void handleAdd(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equalsIgnoreCase("POST")) { send(ex, 405, "Method Not Allowed", "text/plain"); return; }
        Map<String, String> p = parseBody(ex);
        String role = p.getOrDefault("role", "").trim();
        if (!role.equals("Employee")) { send(ex, 403, "{\"error\":\"Only Employee can add item\"}", "application/json"); return; }
        String name = p.getOrDefault("name", "").trim();
        String category = p.getOrDefault("category", "").trim();
        String desc = p.getOrDefault("desc", p.getOrDefault("description", "")).trim();
        String date = p.getOrDefault("date", p.getOrDefault("dateFound", "")).trim();
        String imageData = p.getOrDefault("imageData", p.getOrDefault("photo", ""));
        if (name.isEmpty()) { send(ex, 400, "{\"error\":\"Name required\"}", "application/json"); return; }
        if (!name.matches("[A-Za-z ]+")) { send(ex, 400, "{\"error\":\"Item Name can't have numbers\"}", "application/json"); return; }
        if (desc.isEmpty()) { send(ex, 400, "{\"error\":\"Description required\"}", "application/json"); return; }
        if (date.isEmpty()) { send(ex, 400, "{\"error\":\"Date Found required\"}", "application/json"); return; }
        if (category.isEmpty()) { category = "Personal Belongings"; }
        if (!category.equals("Personal Belongings") && !category.equals("Electronics") && !category.equals("School Supplies")) { send(ex, 400, "{\"error\":\"Invalid category\"}", "application/json"); return; }
        try {
            LocalDate picked = LocalDate.parse(date);
            if (picked.isAfter(LocalDate.now())) { send(ex, 400, "{\"error\":\"Date Found cannot be in the future\"}", "application/json"); return; }
        } catch (Exception e) { send(ex, 400, "{\"error\":\"Invalid date\"}", "application/json"); return; }
        if (imageData == null) imageData = "";
        imageData = imageData.trim();
        if (!imageData.isEmpty()) {
            boolean isPlaceholder = imageData.equals(name.toUpperCase());
            if (!isPlaceholder && imageData.startsWith("data:")) {
                if (!imageData.startsWith("data:image/")) { send(ex, 400, "{\"error\":\"Only image files allowed\"}", "application/json"); return; }
                int comma = imageData.indexOf(",");
                if (comma == -1 || !imageData.substring(0, comma).contains(";base64")) { send(ex, 400, "{\"error\":\"Invalid image data\"}", "application/json"); return; }
                String b64 = imageData.substring(comma + 1).trim();
                if (b64.isEmpty()) { send(ex, 400, "{\"error\":\"Invalid image data\"}", "application/json"); return; }
                try {
                    byte[] decoded = Base64.getDecoder().decode(b64);
                    if (decoded.length > 2 * 1024 * 1024) { send(ex, 400, "{\"error\":\"Image too big. Max 2MB.\"}", "application/json"); return; }
                } catch (IllegalArgumentException e) { send(ex, 400, "{\"error\":\"Invalid image data\"}", "application/json"); return; }
                if (imageData.length() > 2800000) { send(ex, 400, "{\"error\":\"Image too big. Max 2MB.\"}", "application/json"); return; }
            } else if (!isPlaceholder) {
                // Reject arbitrary non-image text rather than treating it as an image placeholder.
                send(ex, 400, "{\"error\":\"Only image files allowed\"}", "application/json"); return;
            }
        }
        if (imageData.isEmpty()) { imageData = name.toUpperCase(); }
        int id = sharedItems.stream().mapToInt(i -> i.id).max().orElse(0) + 1;
        Item it = new Item(id, name, category, desc, date, false, imageData);
        synchronized (sharedItems) { sharedItems.add(0, it); }
        send(ex, 200, "{\"ok\":true,\"id\":" + id + "}", "application/json");
    }
    static void handleClaim(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equalsIgnoreCase("POST")) { send(ex, 405, "Method Not Allowed", "text/plain"); return; }
        Map<String, String> p = parseBody(ex);
        String idStr = p.getOrDefault("id", "").trim();
        if (idStr.isEmpty() || !idStr.matches("[0-9]+")) { send(ex, 400, "{\"error\":\"Invalid id\"}", "application/json"); return; }
        int id = Integer.parseInt(idStr);
        boolean found = false;
        for (Item it : sharedItems) { if (it.id == id) { it.claimed = true; found = true; break; } }
        if (!found) { send(ex, 404, "{\"error\":\"Item not found\"}", "application/json"); return; }
        send(ex, 200, "{\"ok\":true}", "application/json");
    }
    static Map<String, String> parseBody(HttpExchange ex) throws IOException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> map = new HashMap<>();
        if (body.trim().startsWith("{")) {
            String inner = body.trim(); inner = inner.substring(1, inner.lastIndexOf("}"));
            List<String> parts = new ArrayList<>();
            StringBuilder cur = new StringBuilder();
            boolean inQuote = false;
            boolean escaped = false;
            for (int i = 0; i < inner.length(); i++) {
                char c = inner.charAt(i);
                if (escaped) { cur.append(c); escaped = false; continue; }
                if (c == '\\') { cur.append(c); escaped = true; continue; }
                if (c == '"') { inQuote = !inQuote; cur.append(c); continue; }
                if (c == ',' && !inQuote) { parts.add(cur.toString()); cur.setLength(0); continue; }
                cur.append(c);
            }
            if (cur.length() > 0) parts.add(cur.toString());
            for (String part : parts) {
                int colon = part.indexOf(":");
                if (colon == -1) continue;
                String k = part.substring(0, colon).trim().replace("\"", "");
                String v = part.substring(colon + 1).trim();
                if (v.startsWith("\"") && v.endsWith("\"") && v.length() >= 2) { v = v.substring(1, v.length() - 1); }
                v = v.replace("\\\"", "\"").replace("\\\\", "\\");
                map.put(k, v);
            }
            return map;
        }
        for (String part : body.split("&")) {
            String[] kv = part.split("=", 2);
            if (kv.length == 2) { map.put(java.net.URLDecoder.decode(kv[0], "UTF-8"), java.net.URLDecoder.decode(kv[1], "UTF-8")); }
        }
        return map;
    }
    static String esc(String s) { if (s == null) return ""; return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " "); }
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
