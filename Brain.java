package cl.mysticland.dobby;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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

        return send(req).exceptionallyCompose(err -> {
            if (err.getCause() instanceof LimitReached || err instanceof LimitReached) return CompletableFuture.failedFuture(err);
            System.err.println("[Dobby] Reintentando: " + err.getMessage());
            return send(req);
        });
    }

    private static CompletableFuture<JsonObject> send(HttpRequest req) {
        return HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).thenApply(res -> {
            if (res.statusCode() == 429) throw new LimitReached();
            if (res.statusCode() != 200) throw new RuntimeException("Gemini " + res.statusCode() + ": " + res.body());
            StringBuilder all = new StringBuilder();
            for (JsonElement e : JsonParser.parseString(res.body()).getAsJsonObject()
                    .getAsJsonArray("candidates").get(0).getAsJsonObject()
                    .getAsJsonObject("content").getAsJsonArray("parts")) {
                JsonObject o = e.getAsJsonObject();
                if (o.has("text") && !o.has("thought")) all.append(o.get("text").getAsString());
            }
            String text = all.substring(all.indexOf("{"), all.lastIndexOf("}") + 1);
            return JsonParser.parseString(text).getAsJsonObject();
        });
    }

    /** Devuelve la voz como audio mono a 48 kHz. */
    public static CompletableFuture<short[]> speak(String text) {
        JsonObject voice = part("voice", Config.NOMBRE_VOZ.get());
        JsonArray speech = new JsonArray();
        speech.add(voice);
        JsonObject gen = new JsonObject();
        gen.add("speech_config", speech);
        JsonObject body = new JsonObject();
        body.addProperty("model", Config.MODELO_VOZ.get());
        body.addProperty("input", "Di con voz aguda, tierna y alegre, con acento argentino rioplatense: " + text);
        body.add("response_format", part("type", "audio"));
        body.add("generation_config", gen);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/interactions"))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", key())
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();
        return HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).thenApply(res -> {
            if (res.statusCode() != 200) throw new RuntimeException("Voz " + res.statusCode() + ": " + res.body());
            String data = audioData(JsonParser.parseString(res.body()));
            if (data.isEmpty()) throw new RuntimeException("La respuesta de voz no trae audio");
            return to48k(Base64.getDecoder().decode(data));
        });
    }

    /** Busca el campo "data" mas largo de la respuesta. */
    private static String audioData(JsonElement e) {
        String best = "";
        if (e.isJsonArray()) {
            for (JsonElement child : e.getAsJsonArray()) {
                String d = audioData(child);
                if (d.length() > best.length()) best = d;
            }
        } else if (e.isJsonObject()) {
            for (var entry : e.getAsJsonObject().entrySet()) {
                JsonElement v = entry.getValue();
                String d = entry.getKey().equals("data") && v.isJsonPrimitive() ? v.getAsString() : audioData(v);
                if (d.length() > best.length()) best = d;
            }
        }
        return best;
    }

    /** PCM 16 bits mono a 24 kHz (con o sin cabecera WAV) hacia 48 kHz. */
    private static short[] to48k(byte[] b) {
        int start = 0;
        if (b.length > 44 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F') {
            start = 44;
            for (int i = 12; i + 8 < b.length && i < 200; i++) {
                if (b[i] == 'd' && b[i + 1] == 'a' && b[i + 2] == 't' && b[i + 3] == 'a') { start = i + 8; break; }
            }
        }
        int n = (b.length - start) / 2;
        short[] out = new short[n * 2];
        for (int i = 0; i < n; i++) {
            short v = (short) ((b[start + i * 2] & 0xFF) | (b[start + i * 2 + 1] << 8));
            short next = i + 1 < n ? (short) ((b[start + i * 2 + 2] & 0xFF) | (b[start + i * 2 + 3] << 8)) : v;
            out[i * 2] = v;
            out[i * 2 + 1] = (short) ((v + next) / 2);
        }
        return out;
    }
}
