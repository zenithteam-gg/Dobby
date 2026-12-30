package cl.mysticland.dobby;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@ForgeVoicechatPlugin
public class DobbyVoicePlugin implements VoicechatPlugin {
    private VoicechatApi api;
    private final Map<UUID, OpusDecoder> decoders = new ConcurrentHashMap<>();

    @Override
    public String getPluginId() { return DobbyMod.ID; }

    @Override
    public void initialize(VoicechatApi api) { this.api = api; }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, this::onMic);
    }

    private void onMic(MicrophonePacketEvent event) {
        VoicechatConnection connection = event.getSenderConnection();
        Director director = Director.INSTANCE;
        if (connection == null || director == null) return;
        if (!(connection.getPlayer().getPlayer() instanceof ServerPlayer player)) return;
        // Solo decodifica cerca de Dobby
        if (!director.canHear(player)) return;
        byte[] opus = event.getPacket().getOpusEncodedData();
        if (opus.length == 0) return;
        OpusDecoder decoder = decoders.computeIfAbsent(player.getUUID(), k -> api.createDecoder());
        Voice.add(player, decoder.decode(opus));
    }
}
