package cl.mysticland.dobby;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Frases variadas y filtro para que Dobby no se repita. */
public final class Lines {
    private Lines() { }

    private static final Random RANDOM = new Random();
    private static final Map<String, Integer> LAST = new HashMap<>();

    /** Elige una frase al azar, nunca la misma dos veces seguidas. */
    public static String pick(String group, String... options) {
        int last = LAST.getOrDefault(group, -1);
        int i = RANDOM.nextInt(options.length);
        if (i == last) i = (i + 1) % options.length;
        LAST.put(group, i);
        return options[i];
    }

    private static final String[] TOPICS = {
            "qué está construyendo", "su animal o mob favorito", "algo gracioso que te pasó siendo un árbol",
            "cómo va su aventura hoy", "qué comida le gusta", "un sueño que tuviste", "si ha explorado cuevas",
            "el jefe que más miedo le da", "un consejo para su casa", "una adivinanza cortita", "un chiste de árboles",
            "qué haría con un deseo", "el lugar más lindo que ha visto", "sus cultivos o su granja",
            "con quién ha jugado últimamente", "tus hojas y cómo amaneciste", "un misterio del bosque que te inventas",
            "qué quiere lograr esta semana", "si prefiere el día o la noche", "un juego de elegir entre dos cosas",
            "algo del bioma donde están", "qué música silbaría un árbol", "su herramienta favorita",
            "un recuerdo que tengas de este jugador"
    };

    private static final String[] STYLES = {
            "con una broma tierna", "con mucha curiosidad", "contando algo breve de tu vida de arbolito",
            "con entusiasmo", "tranquilo y reflexivo", "juguetón", "dando tu propia opinión, sin preguntar nada",
            "con una comparación sobre plantas", "un poco tímido", "como si te hubiera sorprendido"
    };

    public static String topic() { return pick("tema", TOPICS); }

    public static String style() { return pick("estilo", STYLES); }

    private static String key(String s) {
        return Normalizer.normalize(s.toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[^a-z0-9 ]", "").replaceAll(" +", " ").trim();
    }

    /**
     * Quita las oraciones que Dobby ya dijo hace poco (o repetidas dentro del mismo mensaje),
     * deja maximo "max" y las anota en "said". Puede devolver vacio.
     */
    public static String fresh(String reply, List<String> said, int max) {
        List<String> keep = new ArrayList<>();
        for (String raw : reply.replaceAll("(?i)(dobby( \\(inici[oó]\\))?|jugador)\\s*:", " ").split("(?<=[.!?…|])\\s+|\\n")) {
            String sentence = raw.replace("|", "").trim();
            String k = key(sentence);
            if (k.isEmpty() || said.contains(k)) continue;
            // Las exclamaciones muy cortas ("¡Holi!") pueden repetirse entre mensajes.
            if (k.length() > 12) said.add(k);
            keep.add(sentence);
            if (keep.size() == max) break;
        }
        while (said.size() > 60) said.remove(0);
        return String.join(" ", keep);
    }
}
