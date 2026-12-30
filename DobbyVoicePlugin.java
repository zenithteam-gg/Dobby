package cl.mysticland.dobby;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.audiochannel.EntityAudioChannel;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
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
        registration.registerEvent(VoicechatServerStartedEvent.class, this::onServer);
    }

    private void onServer(VoicechatServerStartedEvent event) {
        VoicechatServerApi server = event.getVoicechat();
        Voice.speaker = new Voice.Speaker() {
            private AudioPlayer playing;

            @Override
            public void speak(net.minecraft.world.entity.Entity entity, short[] audio) {
                if (playing != null) playing.stopPlaying();
                EntityAudioChannel channel = server.createEntityAudioChannel(UUID.randomUUID(), server.fromEntity(entity));
                if (channel == null) return;
                playing = server.createAudioPlayer(channel, server.createEncoder(), audio);
                playing.startPlaying();
            }
        };
    }

    private void onMic(MicrophonePacketEvent event) {
        VoicechatConnection connection = event.getSenderConnection();
        Director director = Director.INSTANCE;
        if (connection == null || director == null) return;
        if (!(connection.getPlayer().getPlayer() instanceof ServerPlayer player)) return;
        // Solo decodifica cerca de Dobby
        if (!director.canHear(player)) return;
        byte[] opus = event.getPacket().getOpusEncodedData();
        if (opus.length == 0) {
            OpusDecoder old = decoders.get(player.getUUID());
            if (old != null) old.resetState();
            return;
        }
        OpusDecoder decoder = decoders.computeIfAbsent(player.getUUID(), k -> api.createDecoder());
        Voice.add(player, decoder.decode(opus));
    }
}
