package studio.wick.musicbotx.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sedmelluq.discord.lavaplayer.player.DefaultAudioPlayerManager;
import com.sedmelluq.discord.lavaplayer.tools.FriendlyException;
import com.sedmelluq.discord.lavaplayer.track.AudioReference;
import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlaybackSourcePolicyTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void blocksPrivateAndSpecialNetworkTargets() throws Exception {
        String[] blocked = {
                "0.0.0.0",
                "10.0.0.1",
                "100.64.0.1",
                "127.0.0.1",
                "169.254.169.254",
                "172.16.0.1",
                "192.168.0.1",
                "198.18.0.1",
                "192.0.2.1",
                "198.51.100.1",
                "203.0.113.1",
                "224.0.0.1",
                "::1",
                "fc00::1",
                "fe80::1",
                "2001:db8::1"
        };
        for (String raw : blocked) {
            assertFalse(PublicNetworkPolicy.isPublic(InetAddress.getByName(raw)), raw);
        }
    }

    @Test
    void allowsPublicUnicastTargets() throws Exception {
        assertTrue(PublicNetworkPolicy.isPublic(InetAddress.getByName("8.8.8.8")));
        assertTrue(PublicNetworkPolicy.isPublic(InetAddress.getByName("1.1.1.1")));
        assertTrue(PublicNetworkPolicy.isPublic(InetAddress.getByName("2001:4860:4860::8888")));
    }

    @Test
    void rejectsLoopbackAlternateFormsAndUrlUserInfo() {
        PlaybackSourcePolicy policy = policy();
        assertThrows(PlaybackSourcePolicy.RejectedSourceException.class,
                () -> policy.requirePublicHttpUrl("http://127.0.0.1/audio.mp3"));
        assertThrows(PlaybackSourcePolicy.RejectedSourceException.class,
                () -> policy.requirePublicHttpUrl("http://2130706433/audio.mp3"));
        assertThrows(PlaybackSourcePolicy.RejectedSourceException.class,
                () -> policy.requirePublicHttpUrl("http://127.1/audio.mp3"));
        assertThrows(PlaybackSourcePolicy.RejectedSourceException.class,
                () -> policy.requirePublicHttpUrl("http://[::1]/audio.mp3"));
        assertThrows(PlaybackSourcePolicy.RejectedSourceException.class,
                () -> policy.requirePublicHttpUrl("http://[::ffff:127.0.0.1]/audio.mp3"));
        assertThrows(PlaybackSourcePolicy.RejectedSourceException.class,
                () -> policy.requirePublicHttpUrl("http://user@example.com/audio.mp3"));
    }

    @Test
    void lavaplayerDnsResolverRejectsPrivateDestinations() {
        PublicOnlyDnsResolver resolver = new PublicOnlyDnsResolver();
        assertThrows(java.net.UnknownHostException.class, () -> resolver.resolve("127.0.0.1"));
        assertThrows(java.net.UnknownHostException.class, () -> resolver.resolve("169.254.169.254"));
    }

    @Test
    void permitsPublicHttpUrl() throws Exception {
        policy().requirePublicHttpUrl("https://8.8.8.8/audio.mp3");
    }

    @Test
    void allowsOnlyFilesInsideMediaRoot() throws Exception {
        PlaybackSourcePolicy policy = policy();
        Files.createDirectories(policy.localMediaRoot());
        Path allowed = Files.writeString(policy.localMediaRoot().resolve("song.mp3"), "audio");
        Path outside = Files.writeString(temporaryDirectory.resolve("secret.mp3"), "secret");

        assertEquals(allowed.toRealPath(), policy.resolveLocalFile("media/song.mp3").orElseThrow());
        assertEquals(allowed.toRealPath(), policy.resolveLocalFile("song.mp3").orElseThrow());
        assertThrows(PlaybackSourcePolicy.RejectedSourceException.class,
                () -> policy.resolveLocalFile(outside.toString()));
        assertThrows(PlaybackSourcePolicy.RejectedSourceException.class,
                () -> policy.resolveLocalFile("media/../secret.mp3"));
        assertThrows(PlaybackSourcePolicy.RejectedSourceException.class,
                () -> policy.resolveLocalFile("\\\\127.0.0.1\\share\\audio.mp3"));
        assertThrows(PlaybackSourcePolicy.RejectedSourceException.class,
                () -> policy.resolveLocalFile("C:\\Windows\\System32\\secret.mp3"));
    }

    @Test
    void leavesNonexistentTextAvailableForNormalSearch() throws Exception {
        assertTrue(policy().resolveLocalFile("ordinary song title").isEmpty());
    }

    @Test
    void sandboxedLavaplayerSourceAllowsMediaAndRejectsOutsideFile() throws Exception {
        PlaybackSourcePolicy policy = policy();
        Files.createDirectories(policy.localMediaRoot());
        Path allowed = Files.write(policy.localMediaRoot().resolve("silence.wav"), silentWave());
        Path outside = Files.write(temporaryDirectory.resolve("outside.wav"), silentWave());
        SandboxedLocalAudioSourceManager source = new SandboxedLocalAudioSourceManager(policy);
        DefaultAudioPlayerManager manager = new DefaultAudioPlayerManager();
        try {
            assertNotNull(source.loadItem(manager, new AudioReference(allowed.toString(), null)));
            assertThrows(FriendlyException.class,
                    () -> source.loadItem(manager, new AudioReference(outside.toString(), null)));
        } finally {
            source.shutdown();
            manager.shutdown();
        }
    }

    private PlaybackSourcePolicy policy() {
        return new PlaybackSourcePolicy(temporaryDirectory.resolve("config.txt"));
    }

    private static byte[] silentWave() {
        ByteBuffer wave = ByteBuffer.allocate(48).order(ByteOrder.LITTLE_ENDIAN);
        wave.put(new byte[]{'R', 'I', 'F', 'F'}).putInt(40);
        wave.put(new byte[]{'W', 'A', 'V', 'E', 'f', 'm', 't', ' '}).putInt(16);
        wave.putShort((short) 1).putShort((short) 1).putInt(8_000).putInt(16_000).putShort((short) 2).putShort((short) 16);
        wave.put(new byte[]{'d', 'a', 't', 'a'}).putInt(4).putInt(0);
        return wave.array();
    }
}
