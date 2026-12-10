package com.ecometrics.desktop;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** Makes REST calls to the existing Express API and Better Auth service. */
public final class ApiClient {
    private final String apiUrl;
    private final String authUrl;
    private final ObjectMapper mapper = new ObjectMapper();
    private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    private final HttpClient http = HttpClient.newBuilder()
            .cookieHandler(cookies)
            .connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public ApiClient(String apiUrl, String authUrl) {
        this.apiUrl = trimSlash(apiUrl);
        this.authUrl = trimSlash(authUrl);
    }

    public JsonNode calculate(Map<String, Object> input) throws IOException, InterruptedException {
        return sendJson(apiUrl + "/api/calculate", "POST", input, false);
    }

    public JsonNode benchmarks() throws IOException, InterruptedException {
        return send(apiUrl + "/api/benchmarks", "GET", null, false);
    }

    public JsonNode footprints() throws IOException, InterruptedException {
        return send(apiUrl + "/api/footprints", "GET", null, false);
    }

    public JsonNode saveFootprint(Map<String, Object> input) throws IOException, InterruptedException {
        return sendJson(apiUrl + "/api/footprints", "POST", input, false);
    }

    public void deleteFootprint(String id) throws IOException, InterruptedException {
        send(apiUrl + "/api/footprints/" + id, "DELETE", null, false);
    }

    public JsonNode signIn(String email, String password) throws IOException, InterruptedException {
        return sendJson(authUrl + "/sign-in/email", "POST",
                Map.of("email", email, "password", password, "callbackURL", "http://localhost:8080"), true);
    }

    public JsonNode signUp(String name, String email, String password) throws IOException, InterruptedException {
        return sendJson(authUrl + "/sign-up/email", "POST",
                Map.of("name", name, "email", email, "password", password,
                        "callbackURL", "http://localhost:8080"), true);
    }

    public JsonNode session() throws IOException, InterruptedException {
        return send(authUrl + "/get-session", "GET", null, true);
    }

    public void signOut() {
        cookies.getCookieStore().removeAll();
    }

    private JsonNode sendJson(String url, String method, Object body, boolean authRequest)
            throws IOException, InterruptedException {
        return send(url, method, mapper.writeValueAsString(body), authRequest);
    }

    private JsonNode send(String url, String method, Object body, boolean authRequest)
            throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(25))
                .header("Accept", "application/json");
        if (authRequest) request.header("Origin", "http://localhost:3000");
        if ("GET".equals(method)) request.GET();
        else if ("DELETE".equals(method)) request.DELETE();
        else request.header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString((String) body));

        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        JsonNode result = response.body().isBlank() ? mapper.createObjectNode() : mapper.readTree(response.body());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            String message = result.path("message").asText(result.path("error").asText(response.statusCode() + " request failed"));
            throw new IOException(message);
        }
        return result;
    }

    private static String trimSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
