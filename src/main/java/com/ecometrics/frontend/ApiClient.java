package com.ecometrics.frontend;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class ApiClient {
    private final RestClient client;
    public ApiClient(@Value("${ecometrics.api-url}") String apiUrl) {
        this.client = RestClient.builder().baseUrl(apiUrl).build();
    }

    public JsonNode calculate(Map<String, Object> input) {
        return client.post().uri("/api/calculate").contentType(MediaType.APPLICATION_JSON)
                .body(input).retrieve().body(JsonNode.class);
    }

    public JsonNode benchmarks() {
        return client.get().uri("/api/benchmarks").retrieve().body(JsonNode.class);
    }

    public JsonNode history(String cookie) {
        return client.get().uri("/api/footprints").header(HttpHeaders.COOKIE, cookie)
                .retrieve().body(JsonNode.class);
    }

    public JsonNode save(Map<String, Object> input, String cookie) {
        return client.post().uri("/api/footprints").header(HttpHeaders.COOKIE, cookie)
                .contentType(MediaType.APPLICATION_JSON).body(input).retrieve().body(JsonNode.class);
    }

    public void delete(String id, String cookie) {
        client.delete().uri("/api/footprints/{id}", id).header(HttpHeaders.COOKIE, cookie)
                .retrieve().toBodilessEntity();
    }
}
