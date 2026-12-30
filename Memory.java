package cl.mysticland.dobby;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Memory {
    public static class Friend {
        public String nombre = "";
        public int amistad = 0;
        public int ganadoHoy = 0;
        public String dia = "";
        public String ultimoRegalo = "";
        public boolean voz = true;
        public List<String> recuerdos = new ArrayList<>();
        public List<String> charla = new ArrayList<>();
        public List<String> incidentes = new ArrayList<>();
    }

    public Map<String, Friend> jugadores = new HashMap<>();
    public List<String> personalidad = new ArrayList<>();
    public List<String> mundo = new ArrayList<>();
    public List<String> dichas = new ArrayList<>();
    public String diaMensajes = "";
    public int mensajes = 0;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static String today() { return LocalDate.now().toString(); }

    public Friend friend(String uuid, String name) {
        Friend f = jugadores.computeIfAbsent(uuid, k -> new Friend());
        f.nombre = name;
        if (!today().equals(f.dia)) { f.dia = today(); f.ganadoHoy = 0; }
        return f;
    }

    public static void remember(List<String> list, String text, int max) {
        if (text == null || text.isBlank() || list.contains(text)) return;
        list.add(text.length() > 160 ? text.substring(0, 160) : text);
        while (list.size() > max) list.remove(0);
    }

    public static Memory load(Path file) {
        try {
            if (Files.exists(file)) {
                Memory m = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Memory.class);
                if (m != null) return m;
            }
        } catch (Exception e) {
            System.err.println("[Dobby] No se pudo leer la memoria: " + e.getMessage());
            try { Files.copy(file, file.resolveSibling("dobby_memoria.rota.json"), StandardCopyOption.REPLACE_EXISTING); }
            catch (IOException ignored) { }
        }
        return new Memory();
    }

    public void save(Path file) {
        try { Files.writeString(file, GSON.toJson(this), StandardCharsets.UTF_8); }
        catch (IOException e) { System.err.println("[Dobby] No se pudo guardar la memoria: " + e.getMessage()); }
    }
}
