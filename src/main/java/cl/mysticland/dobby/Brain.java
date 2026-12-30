package cl.mysticland.dobby;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;

public class Brain {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public static class LimitReached extends RuntimeException { }

    public static String key() {
        String k = Config.API_KEY.get().trim();
        if (k.isEmpty()) k = System.getenv().getOrDefault("GEMINI_API_KEY", "");
        return k;
    }

    private static JsonObject part(String key, String value) {
        JsonObject o = new JsonObject();
        o.addProperty(key, value);
        return o;
    }

    /** wav puede ser null (mensaje escrito). */
    public static CompletableFuture<JsonObject> ask(String system, String user, byte[] wav) {
        JsonArray sysParts = new JsonArray();
        sysParts.add(part("text", system));
        JsonObject sys = new JsonObject();
        sys.add("parts", sysParts);

        JsonArray parts = new JsonArray();
        parts.add(part("text", user));
        if (wav != null) {
            JsonObject data = new JsonObject();
            data.addProperty("mime_type", "audio/wav");
            data.addProperty("data", Base64.getEncoder().encodeToString(wav));
            JsonObject audio = new JsonObject();
            audio.add("inline_data", data);
            parts.add(audio);
        }
        JsonObject content = new JsonObject();
        content.addProperty("role", "user");
        content.add("parts", parts);
        JsonArray contents = new JsonArray();
        contents.add(content);

        JsonObject gen = new JsonObject();
        gen.addProperty("responseMimeType", "application/json");

        JsonObject body = new JsonObject();
        body.add("system_instruction", sys);
        body.add("contents", contents);
        body.add("generationConfig", gen);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + Config.MODELO.get() + ":generateContent"))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", key())
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();

        return HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).thenApply(res -> {
            if (res.statusCode() == 429) throw new LimitReached();
            if (res.statusCode() != 200) throw new RuntimeException("Gemini " + res.statusCode() + ": " + res.body());
            String text = JsonParser.parseString(res.body()).getAsJsonObject()
                    .getAsJsonArray("candidates").get(0).getAsJsonObject()
                    .getAsJsonObject("content").getAsJsonArray("parts").get(0).getAsJsonObject()
                    .get("text").getAsString();
            return JsonParser.parseString(text).getAsJsonObject();
        });
    }
}
