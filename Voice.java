package cl.mysticland.dobby;

import net.minecraft.server.level.ServerPlayer;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Junta el audio de cada jugador. No depende de Simple Voice Chat. */
public class Voice {
    static class Clip {
        final ServerPlayer player;
        final ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        volatile long last;
        Clip(ServerPlayer p) { player = p; }
    }

    interface Speaker { void speak(net.minecraft.world.entity.Entity entity, short[] audio); }

    /** Lo pone el plugin de Simple Voice Chat cuando arranca. */
    static volatile Speaker speaker;

    static final Map<UUID, Clip> CLIPS = new ConcurrentHashMap<>();

    /** Recibe audio mono a 48 kHz y lo guarda a 16 kHz. */
    static void add(ServerPlayer player, short[] samples) {
        Clip c = CLIPS.computeIfAbsent(player.getUUID(), k -> new Clip(player));
        synchronized (c) {
            c.last = System.currentTimeMillis();
            if (c.pcm.size() >= 16000 * 2 * 15) return;
            for (int i = 0; i + 2 < samples.length; i += 3) {
                int v = (samples[i] + samples[i + 1] + samples[i + 2]) / 3;
                c.pcm.write(v & 0xFF);
                c.pcm.write((v >> 8) & 0xFF);
            }
        }
    }

    /** Se llama en cada tick: cuando alguien deja de hablar, se envia. */
    static void flush(Director director) {
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, Clip> e : CLIPS.entrySet()) {
            Clip c = e.getValue();
            if (now - c.last < 900) continue;
            CLIPS.remove(e.getKey());
            byte[] pcm;
            synchronized (c) { pcm = c.pcm.toByteArray(); }
            if (pcm.length > 16000 && director.canHear(c.player)) director.heard(c.player, null, wav(pcm));
        }
    }

    private static void normalize(byte[] pcm) {
        ByteBuffer b = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN);
        int peak = 1;
        for (int i = 0; i + 1 < pcm.length; i += 2) peak = Math.max(peak, Math.abs(b.getShort(i)));
        float gain = Math.min(12F, 28000F / peak);
        for (int i = 0; i + 1 < pcm.length; i += 2) b.putShort(i, (short) (b.getShort(i) * gain));
    }

    private static byte[] wav(byte[] pcm) {
        normalize(pcm);
        ByteBuffer b = ByteBuffer.allocate(44 + pcm.length).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + pcm.length).put("WAVEfmt ".getBytes());
        b.putInt(16).putShort((short) 1).putShort((short) 1).putInt(16000).putInt(32000).putShort((short) 2).putShort((short) 16);
        b.put("data".getBytes()).putInt(pcm.length).put(pcm);
        return b.array();
    }
}
