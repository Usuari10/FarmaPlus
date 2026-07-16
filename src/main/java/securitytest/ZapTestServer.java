package securitytest;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dao.impl.ClienteDAOImpl;
import dao.impl.ProductoDAOImpl;
import dao.impl.UsuarioDAOImpl;
import model.Cliente;
import model.Producto;
import model.Usuario;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * Adaptador HTTP local para pruebas académicas con OWASP ZAP.
 * Ejecutar solo en un entorno autorizado y con una base de datos de pruebas.
 */
public final class ZapTestServer {
    private static final int PORT = 9090;
    private static final int MAX_BODY_BYTES = 4096;
    private static final int MAX_SEARCH_LENGTH = 100;
    private static final long TOKEN_DURATION_MILLIS = Duration.ofMinutes(30).toMillis();

    /** Token -> fecha de expiración en milisegundos. Solo vive en memoria. */
    private static final Map<String, Long> TOKENS = new ConcurrentHashMap<>();

    private ZapTestServer() {
    }

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
        server.createContext("/", ZapTestServer::inicio);
        server.createContext("/openapi.yaml", ZapTestServer::openApi);
        server.createContext("/api/health", ZapTestServer::health);
        server.createContext("/api/productos", ZapTestServer::productos);
        server.createContext("/api/clientes", ZapTestServer::clientes);
        server.createContext("/api/login", ZapTestServer::login);
        server.setExecutor(Executors.newFixedThreadPool(6));
        server.start();

        System.out.println("FarmaPlus - Adaptador local para OWASP ZAP");
        System.out.println("Servidor: http://127.0.0.1:" + PORT);
        System.out.println("OpenAPI:  http://127.0.0.1:" + PORT + "/openapi.yaml");
        System.out.println("Clientes requiere token Bearer obtenido en POST /api/login");
        System.out.println("Detener con Ctrl+C");
    }

    private static void inicio(HttpExchange exchange) throws IOException {
        if (!rutaExacta(exchange, "/")) return;
        if (!metodo(exchange, "GET")) return;

        String html = """
                <!doctype html>
                <html lang="es">
                <head><meta charset="utf-8"><title>FarmaPlus ZAP</title></head>
                <body>
                    <h1>FarmaPlus - API académica de pruebas</h1>
                    <p>Endpoints disponibles para análisis autorizado con OWASP ZAP.</p>
                    <ul>
                        <li><a href="/api/health">/api/health</a></li>
                        <li><a href="/api/productos?buscar=paracetamol">/api/productos</a></li>
                        <li>/api/clientes (requiere Authorization: Bearer TOKEN)</li>
                        <li><a href="/openapi.yaml">/openapi.yaml</a></li>
                    </ul>
                </body>
                </html>
                """;
        responder(exchange, 200, "text/html; charset=UTF-8", html);
    }

    private static void openApi(HttpExchange exchange) throws IOException {
        if (!rutaExacta(exchange, "/openapi.yaml")) return;
        if (!metodo(exchange, "GET")) return;

        try (InputStream in = ZapTestServer.class.getResourceAsStream("/security/openapi-farmaplus.yaml")) {
            if (in == null) {
                responderJson(exchange, 404, "{\"error\":\"OpenAPI no encontrado\"}");
                return;
            }
            responder(exchange, 200, "application/yaml; charset=UTF-8",
                    new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static void health(HttpExchange exchange) throws IOException {
        if (!rutaExacta(exchange, "/api/health")) return;
        if (!metodo(exchange, "GET")) return;

        responderJson(exchange, 200,
                "{\"status\":\"ok\",\"system\":\"FarmaPlus\",\"mode\":\"security-test\"}");
    }

    private static void productos(HttpExchange exchange) throws IOException {
        if (!rutaExacta(exchange, "/api/productos")) return;
        if (!metodo(exchange, "GET")) return;

        String buscar = parametros(exchange.getRequestURI())
                .getOrDefault("buscar", "")
                .trim()
                .toLowerCase(Locale.ROOT);

        if (!entradaBusquedaValida(buscar)) {
            responderJson(exchange, 400, "{\"error\":\"Parámetro de búsqueda no válido\"}");
            return;
        }

        List<Producto> productos = new ProductoDAOImpl().listarConStockTodos();
        StringBuilder json = new StringBuilder("{\"items\":[");
        int agregados = 0;

        for (Producto p : productos) {
            if (!buscar.isBlank()
                    && !contiene(p.getCodigo(), buscar)
                    && !contiene(p.getNombre(), buscar)
                    && !contiene(p.getLaboratorio(), buscar)
                    && !contiene(p.getCategoriaNombre(), buscar)) {
                continue;
            }

            if (agregados++ > 0) json.append(',');
            json.append("{\"id\":").append(p.getIdMedicamento())
                    .append(",\"codigo\":\"").append(esc(p.getCodigo())).append("\"")
                    .append(",\"nombre\":\"").append(esc(p.getNombre())).append("\"")
                    .append(",\"precio\":").append(String.format(Locale.US, "%.2f", p.getPrecio()))
                    .append(",\"stock\":").append(p.getStock()).append('}');

            if (agregados >= 50) break;
        }

        json.append("],\"count\":").append(agregados).append('}');
        responderJson(exchange, 200, json.toString());
    }

    private static void clientes(HttpExchange exchange) throws IOException {
        if (!rutaExacta(exchange, "/api/clientes")) return;
        if (!metodo(exchange, "GET")) return;
        if (!autorizado(exchange)) return;

        Map<String, String> params = parametros(exchange.getRequestURI());
        String buscar = params.getOrDefault("buscar", "").trim().toLowerCase(Locale.ROOT);
        String dni = params.getOrDefault("dni", "").trim();

        if (!entradaBusquedaValida(buscar) || dni.length() > 20 || contieneCaracterControl(dni)) {
            responderJson(exchange, 400, "{\"error\":\"Parámetros de búsqueda no válidos\"}");
            return;
        }

        List<Cliente> clientes = new ClienteDAOImpl().listarTodos();
        StringBuilder json = new StringBuilder("{\"items\":[");
        int agregados = 0;

        for (Cliente c : clientes) {
            if (!dni.isBlank() && !dni.equals(c.getDni())) continue;
            if (!buscar.isBlank()
                    && !contiene(c.getDni(), buscar)
                    && !contiene(c.getNombreCompleto(), buscar)
                    && !contiene(c.getTelefono(), buscar)
                    && !contiene(c.getCorreo(), buscar)) {
                continue;
            }

            if (agregados++ > 0) json.append(',');
            json.append("{\"id\":").append(c.getIdCliente())
                    .append(",\"documento\":\"").append(esc(c.getDni())).append("\"")
                    .append(",\"nombre\":\"").append(esc(c.getNombreCompleto())).append("\"")
                    .append(",\"telefono\":\"").append(esc(c.getTelefono())).append("\"}");

            if (agregados >= 50) break;
        }

        json.append("],\"count\":").append(agregados).append('}');
        responderJson(exchange, 200, json.toString());
    }

    private static void login(HttpExchange exchange) throws IOException {
        if (!rutaExacta(exchange, "/api/login")) return;
        if (!metodo(exchange, "POST")) return;

        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("application/json")) {
            responderJson(exchange, 415, "{\"error\":\"Content-Type debe ser application/json\"}");
            return;
        }

        byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            responderJson(exchange, 413, "{\"error\":\"Cuerpo de solicitud demasiado grande\"}");
            return;
        }

        String cuerpo = new String(body, StandardCharsets.UTF_8).trim();
        if (!cuerpo.startsWith("{") || !cuerpo.endsWith("}")) {
            responderJson(exchange, 400, "{\"error\":\"JSON no válido\"}");
            return;
        }

        Map<String, String> datos = jsonSimple(cuerpo);
        String usuario = datos.getOrDefault("usuario", "").trim();
        String contrasena = datos.getOrDefault("contrasena", "");

        if (usuario.isBlank() || contrasena.isBlank()
                || "null".equalsIgnoreCase(usuario)
                || "null".equalsIgnoreCase(contrasena)) {
            responderJson(exchange, 400, "{\"error\":\"usuario y contrasena son obligatorios\"}");
            return;
        }

        if (usuario.length() > 100 || contrasena.length() > 200
                || contieneCaracterControl(usuario) || contieneCaracterControl(contrasena)) {
            responderJson(exchange, 400, "{\"error\":\"Credenciales con formato no válido\"}");
            return;
        }

        Usuario autenticado = new UsuarioDAOImpl().autenticar(usuario, contrasena);
        if (autenticado == null) {
            responderJson(exchange, 401, "{\"authenticated\":false,\"message\":\"Credenciales inválidas\"}");
            return;
        }

        limpiarTokensExpirados();
        String token = UUID.randomUUID().toString();
        TOKENS.put(token, System.currentTimeMillis() + TOKEN_DURATION_MILLIS);

        responderJson(exchange, 200,
                "{\"authenticated\":true,\"usuario\":\""
                        + esc(autenticado.getNombreUsuario())
                        + "\",\"rol\":\""
                        + esc(autenticado.getRol())
                        + "\",\"token\":\""
                        + token
                        + "\",\"tokenType\":\"Bearer\",\"expiresIn\":1800}");
    }

    private static boolean autorizado(HttpExchange exchange) throws IOException {
        limpiarTokensExpirados();

        String authorization = exchange.getRequestHeaders().getFirst("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            exchange.getResponseHeaders().set("WWW-Authenticate", "Bearer");
            responderJson(exchange, 401, "{\"error\":\"Autenticación requerida\"}");
            return false;
        }

        String token = authorization.substring("Bearer ".length()).trim();
        Long expiry = TOKENS.get(token);
        if (expiry == null || expiry <= System.currentTimeMillis()) {
            TOKENS.remove(token);
            exchange.getResponseHeaders().set("WWW-Authenticate", "Bearer error=\"invalid_token\"");
            responderJson(exchange, 401, "{\"error\":\"Token inválido o expirado\"}");
            return false;
        }

        return true;
    }

    private static void limpiarTokensExpirados() {
        long ahora = System.currentTimeMillis();
        TOKENS.entrySet().removeIf(entry -> entry.getValue() <= ahora);
    }

    private static boolean rutaExacta(HttpExchange exchange, String permitida) throws IOException {
        String actual = exchange.getRequestURI().getPath();
        if (permitida.equals(actual)) return true;

        responderJson(exchange, 404, "{\"error\":\"Ruta no encontrada\"}");
        return false;
    }

    private static boolean metodo(HttpExchange exchange, String permitido) throws IOException {
        if (permitido.equalsIgnoreCase(exchange.getRequestMethod())) return true;

        exchange.getResponseHeaders().set("Allow", permitido);
        responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
        return false;
    }

    private static void responderJson(HttpExchange exchange, int estado, String contenido) throws IOException {
        responder(exchange, estado, "application/json; charset=UTF-8", contenido);
    }

    private static void responder(HttpExchange exchange, int estado, String contentType, String contenido)
            throws IOException {
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", contentType);
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("X-Frame-Options", "DENY");
        headers.set(
                "Content-Security-Policy",
                "default-src 'none'; base-uri 'none'; frame-ancestors 'none'; "
                        + "form-action 'none'; object-src 'none'"
        );
        headers.set("Referrer-Policy", "no-referrer");
        headers.set("Cache-Control", "no-store, max-age=0");
        headers.set("Pragma", "no-cache");
        headers.set("Permissions-Policy", "geolocation=(), camera=(), microphone=()");
        headers.set("Cross-Origin-Resource-Policy", "same-origin");
        headers.set("Cross-Origin-Opener-Policy", "same-origin");

        byte[] bytes = contenido.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(estado, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static Map<String, String> parametros(URI uri) {
        return parametrosTexto(uri.getRawQuery());
    }

    private static Map<String, String> parametrosTexto(String texto) {
        Map<String, String> valores = new LinkedHashMap<>();
        if (texto == null || texto.isBlank()) return valores;

        for (String par : texto.split("&")) {
            String[] kv = par.split("=", 2);
            String clave = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String valor = kv.length > 1
                    ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8)
                    : "";
            valores.put(clave, valor);
        }

        return valores;
    }

    private static Map<String, String> jsonSimple(String json) {
        Map<String, String> valores = new LinkedHashMap<>();
        String limpio = json.trim().replaceAll("^[{]|[}]$", "");

        for (String parte : limpio.split(",")) {
            String[] kv = parte.split(":", 2);
            if (kv.length == 2) {
                String clave = kv[0].trim().replaceAll("^\"|\"$", "");
                String valor = kv[1].trim().replaceAll("^\"|\"$", "")
                        .replace("\\\"", "\"")
                        .replace("\\\\", "\\");
                valores.put(clave, valor);
            }
        }

        return valores;
    }

    private static boolean entradaBusquedaValida(String valor) {
        return valor.length() <= MAX_SEARCH_LENGTH && !contieneCaracterControl(valor);
    }

    private static boolean contieneCaracterControl(String valor) {
        if (valor == null) return false;
        return valor.chars().anyMatch(c -> Character.isISOControl(c) && !Character.isWhitespace(c));
    }

    private static boolean contiene(String valor, String buscar) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(buscar);
    }

    private static String esc(String valor) {
        if (valor == null) return "";
        return valor.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
