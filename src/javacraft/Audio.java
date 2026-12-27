package javacraft;

import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import javax.sound.sampled.*;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Authentic Minecraft OGG Vorbis audio engine using LWJGL STBVorbis + stereo 44.1kHz PCM mixer:
 * - Decodes real Minecraft 1.21.1 .ogg SFX from ./sounds/ (step/, dig/, random/, damage/, mob/, ambient/cave/)
 * - Streams 3 classic background tracks (calm1, calm2, calm3) in both Title Menu & In-Game with 1-3 min pauses
 * - Streams all 19 Jukebox music discs (sounds/records/*.ogg) with instant start/stop & zero overlap
 * - Plays spooky ambient/cave/*.ogg sounds every 2-5 min (faster underground / in darkness)
 */
public final class Audio {
    private static final int RATE = 44100;
    private static final int CHUNK = 1024;
    public static final int CAT_BLOCK = 0, CAT_HOSTILE = 1, CAT_FRIENDLY = 2, CAT_PLAYER = 3,
            CAT_AMBIENT = 4, CAT_WEATHER = 5, CAT_RECORDS = 6, CAT_VOICE = 7;
    private static final File SOUNDS_DIR = new File("sounds");

    public static final class Subtitle {
        public final String text;
        public final double x, y, z;
        public final boolean spatial;
        public double expiry;
        Subtitle(String t, double x, double y, double z, boolean sp, double exp) {
            text = t; this.x = x; this.y = y; this.z = z; spatial = sp; expiry = exp;
        }
    }
    private static final ArrayList<Subtitle> subtitles = new ArrayList<>();

    public static void pushSubtitle(String text, double x, double y, double z, boolean spatial) {
        if (!Settings.showSubtitles || text == null || text.isEmpty()) return;
        double now = System.nanoTime() * 1e-9;
        synchronized (subtitles) {
            for (int i = subtitles.size() - 1; i >= 0; i--) {
                Subtitle s = subtitles.get(i);
                if (s.expiry < now) { subtitles.remove(i); continue; }
                if (s.text.equals(text)) { s.expiry = now + 2.8; return; }
            }
            subtitles.add(new Subtitle(text, x, y, z, spatial, now + 2.8));
            if (subtitles.size() > 8) subtitles.remove(0);
        }
    }

    public static List<Subtitle> activeSubtitles() {
        double now = System.nanoTime() * 1e-9;
        synchronized (subtitles) {
            subtitles.removeIf(s -> s.expiry < now);
            return new ArrayList<>(subtitles);
        }
    }

    private static int mobCat(int mobType) {
        return MobRegistry.get(mobType).soundHostile ? CAT_HOSTILE : CAT_FRIENDLY;
    }

    private static final class SfxClip {
        final float[] samples; // mono float PCM normalized [-1..1]
        final float rateRatio; // sourceSampleRate / 44100f
        SfxClip(float[] s, int sr) { samples = s; rateRatio = sr / (float) RATE; }
    }

    private static final class Voice {
        SfxClip clip;
        double pos;
        float speed, vol, panL, panR;
        int cat;
        boolean active;
    }

    /** Low-RAM streaming OGG Vorbis decoder (for calm1-3 background music & all 19 Jukebox discs). */
    private static final class OggStream {
        long decoder;
        ByteBuffer oggData;
        int channels, sampleRate;
        double rateRatio;
        float[] srcL = new float[2048], srcR = new float[2048];
        int srcLen = 0;
        double srcPos = 0;
        ShortBuffer tmpPcm;
        boolean eof;
        boolean isRecord;
        String trackName;

        static OggStream open(File f, boolean isRecord, String trackName) {
            if (f == null || !f.exists()) return null;
            ByteBuffer mem = null;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                byte[] bytes = Files.readAllBytes(f.toPath());
                mem = MemoryUtil.memAlloc(bytes.length);
                mem.put(bytes).flip();
                IntBuffer err = stack.mallocInt(1);
                long dec = STBVorbis.stb_vorbis_open_memory(mem, err, null);
                if (dec == 0L) {
                    MemoryUtil.memFree(mem);
                    return null;
                }
                STBVorbisInfo info = STBVorbisInfo.malloc(stack);
                STBVorbis.stb_vorbis_get_info(dec, info);
                OggStream st = new OggStream();
                st.decoder = dec;
                st.oggData = mem;
                st.channels = Math.max(1, info.channels());
                st.sampleRate = Math.max(8000, info.sample_rate());
                st.rateRatio = st.sampleRate / (double) RATE;
                st.tmpPcm = MemoryUtil.memAllocShort(2048 * st.channels);
                st.isRecord = isRecord;
                st.trackName = trackName;
                return st;
            } catch (Throwable t) {
                if (mem != null) MemoryUtil.memFree(mem);
                return null;
            }
        }

        private void refill() {
            if (decoder == 0L || eof) return;
            tmpPcm.clear();
            int got = STBVorbis.stb_vorbis_get_samples_short_interleaved(decoder, channels, tmpPcm);
            if (got <= 0) {
                eof = true;
                srcLen = 0;
                return;
            }
            if (srcL.length < got) { srcL = new float[got]; srcR = new float[got]; }
            if (channels == 1) {
                for (int i = 0; i < got; i++) {
                    float v = tmpPcm.get(i) / 32768f;
                    srcL[i] = v; srcR[i] = v;
                }
            } else {
                for (int i = 0; i < got; i++) {
                    srcL[i] = tmpPcm.get(i * channels) / 32768f;
                    srcR[i] = tmpPcm.get(i * channels + 1) / 32768f;
                }
            }
            srcLen = got;
            srcPos = 0;
        }

        void mixInto(float[] outL, float[] outR, float vol) {
            mixInto(outL, outR, vol, vol);
        }

        void mixInto(float[] outL, float[] outR, float volL, float volR) {
            if (decoder == 0L || eof) return;
            for (int i = 0; i < outL.length; i++) {
                if (srcPos >= srcLen - 1) {
                    refill();
                    if (eof || srcLen == 0) break;
                }
                int idx = (int) srcPos;
                float frac = (float) (srcPos - idx);
                int idx1 = Math.min(idx + 1, srcLen - 1);
                outL[i] += (srcL[idx] + (srcL[idx1] - srcL[idx]) * frac) * volL;
                outR[i] += (srcR[idx] + (srcR[idx1] - srcR[idx]) * frac) * volR;
                srcPos += rateRatio;
            }
        }

        void close() {
            if (decoder != 0L) {
                try { STBVorbis.stb_vorbis_close(decoder); } catch (Throwable ignored) {}
                decoder = 0L;
            }
            if (oggData != null) {
                MemoryUtil.memFree(oggData);
                oggData = null;
            }
            if (tmpPcm != null) {
                MemoryUtil.memFree(tmpPcm);
                tmpPcm = null;
            }
            eof = true;
        }
    }

    private static volatile boolean running;
    private static Thread mixThread;
    private static final Voice[] voices = new Voice[32];
    private static Voice wingWind;

    public static void updateWingWind(Player p) {
        if (!running) return;
        double speed2 = p == null || !p.gliding ? 0 : p.vx*p.vx + p.vy*p.vy + p.vz*p.vz;
        float gain = speed2 < .01 ? 0 : (float)Math.min(1,speed2/4) * Math.min(1f, Math.max(0,p.glideTicks-7)/14f);
        SfxClip clip = gain > 0 ? loadClip("item/elytra/elytra_loop.ogg") : null;
        synchronized (voices) {
            if (clip == null) {
                if (wingWind != null) wingWind.active = false;
                wingWind = null;
                return;
            }
            if (wingWind == null) {
                for (Voice v : voices) if (!v.active) {
                    wingWind = v;
                    v.clip = clip; v.cat = CAT_PLAYER; v.pos = 0;
                    v.panL = v.panR = .707f; v.active = true;
                    break;
                }
            }
            if (wingWind != null) {
                wingWind.vol = gain;
                wingWind.speed = 1f + Math.max(0,gain-.8f);
            }
        }
    }
    private static final Random rnd = new Random(System.nanoTime() ^ 0x5DEECE66DL);
    private static final ConcurrentHashMap<String, SfxClip> clipCache = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, List<File>> groupCache = new ConcurrentHashMap<>();

    // 3D Spatial Audio Listener state (updated every frame from Player position & yaw!)
    private static volatile double lisX, lisY, lisZ;
    private static volatile float lisYaw;

    public static void setListener(double x, double y, double z, float yaw) {
        lisX = x; lisY = y; lisZ = z; lisYaw = yaw;
    }

    // Music & Jukebox stream state (strictly single active stream + shuffled non-repeating dimension music pools)
    private static final Object streamLock = new Object();
    private static OggStream activeStream;
    private static int activeJukeboxX, activeJukeboxY, activeJukeboxZ;
    private static boolean jukeboxPlaying;
    private static volatile int currentDimension = 0;
    private static double bgMusicCooldown = 4.0; // First track starts gently ~4s after launch
    // A separate score directory leaves existing local audio libraries intact.
    private static final File SCORE_DIR = new File(SOUNDS_DIR,"luma/music").isDirectory()
            ? new File(SOUNDS_DIR,"luma") : SOUNDS_DIR;
    private static List<File> overworldMusic = Collections.emptyList();
    private static List<File> netherMusic = Collections.emptyList();
    private static List<File> endMusic = Collections.emptyList();
    private static final List<File> overworldQueue = new ArrayList<>();
    private static final List<File> netherQueue = new ArrayList<>();
    private static final List<File> endQueue = new ArrayList<>();
    private static String lastOverworldTrack = "", lastNetherTrack = "", lastEndTrack = "";

    private static synchronized void ensureMusicScanned() {
        if (overworldMusic.isEmpty()) overworldMusic = scanOggs(new File(SCORE_DIR, "music/game"));
        if (netherMusic.isEmpty()) netherMusic = scanOggs(new File(SCORE_DIR, "music/nether"));
        if (endMusic.isEmpty()) endMusic = scanOggs(new File(SCORE_DIR, "music/end"));
    }

    public static int musicTrackCount(int dim) {
        ensureMusicScanned();
        if (dim == 1) return netherMusic.size();
        if (dim == 2) return endMusic.size();
        return overworldMusic.size();
    }

    public static List<String> getAllMusicTrackIds() {
        ensureMusicScanned();
        List<String> ids = new ArrayList<>();
        ids.add("auto");
        List<File> ov = new ArrayList<>(overworldMusic);
        ov.sort(Comparator.comparing(File::getName));
        for (File f : ov) ids.add("game/" + f.getName());
        List<File> ne = new ArrayList<>(netherMusic);
        ne.sort(Comparator.comparing(File::getName));
        for (File f : ne) ids.add("nether/" + f.getName());
        List<File> en = new ArrayList<>(endMusic);
        en.sort(Comparator.comparing(File::getName));
        for (File f : en) ids.add("end/" + f.getName());
        return ids;
    }

    public static String getMusicDisplayName(String trackId) {
        if (trackId == null || trackId.isEmpty() || "auto".equals(trackId)) {
            return "Авто (по измерению)";
        }
        String dimTag = "";
        String fname = trackId;
        if (trackId.startsWith("nether/")) { dimTag = " (Незер)"; fname = trackId.substring(7); }
        else if (trackId.startsWith("end/")) { dimTag = " (Энд)"; fname = trackId.substring(4); }
        else if (trackId.startsWith("game/")) { fname = trackId.substring(5); }
        if (fname.endsWith(".ogg")) fname = fname.substring(0, fname.length() - 4);
        String pretty;
        switch (fname) {
            case "first_light": pretty = "Первый луч"; break;
            case "meadow_path": pretty = "Луговая тропа"; break;
            case "dusk_river": pretty = "Река в сумерках"; break;
            case "pine_frost": pretty = "Иней на хвое"; break;
            case "open_fields": pretty = "На просторе"; break;
            case "home_fire": pretty = "Домашнее тепло"; break;
            case "orchard": pretty = "Старый сад"; break;
            case "snowline": pretty = "Снежная граница"; break;
            case "canyon": pretty = "Тропа над каньоном"; break;
            case "trail_island": pretty = "Островок"; break;
            case "birches": pretty = "Берёзовая роща"; break;
            case "desert_evening": pretty = "Вечер в пустыне"; break;
            case "garden": pretty = "Мята и шалфей"; break;
            case "quiet_rain": pretty = "Тихий дождь"; break;
            case "lake": pretty = "За озером"; break;
            case "clear_sky": pretty = "Ясное небо"; break;
            case "autumn_embers": pretty = "Угли осени"; break;
            case "echo": pretty = "Эхо колодца"; break;
            case "midnight_lantern": pretty = "Полночный фонарь"; break;
            case "valley": pretty = "Зелёная долина"; break;
            case "crystals": pretty = "Подземные кристаллы"; break;
            case "dawn": pretty = "Солнце над камнем"; break;
            case "distant_thunder": pretty = "Далёкий гром"; break;
            case "lava_sea": pretty = "Море лавы"; break;
            case "basalt_arch": pretty = "Базальтовые арки"; break;
            case "embers": pretty = "Искры во тьме"; break;
            case "ashfall": pretty = "Пеплопад"; break;
            case "descent": pretty = "Долгий спуск"; break;
            case "crimson_grove": pretty = "Багровая роща"; break;
            case "gateway": pretty = "Руины врат"; break;
            case "void": pretty = "За краем"; break;
            case "horizon": pretty = "Последняя битва"; break;
            case "homecoming": pretty = "Возвращение"; break;
            default: {
                StringBuilder sb = new StringBuilder();
                for (String w : fname.split("_")) {
                    if (w.isEmpty()) continue;
                    if (sb.length() > 0) sb.append(' ');
                    sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
                }
                pretty = sb.toString();
            }
        }
        return pretty + dimTag;
    }

    public static void selectMusicTrack(String trackId) {
        Settings.selectedMusicTrack = (trackId == null || trackId.isEmpty()) ? "auto" : trackId;
        synchronized (streamLock) {
            if (activeStream != null && !activeStream.isRecord) {
                activeStream.close();
                activeStream = null;
            }
            if (!"auto".equals(Settings.selectedMusicTrack)) {
                File f = new File(SCORE_DIR, "music/" + Settings.selectedMusicTrack);
                if (f.isFile()) {
                    if (activeStream != null) {
                        activeStream.close();
                        activeStream = null;
                        jukeboxPlaying = false;
                    }
                    activeStream = OggStream.open(f, false, f.getName());
                    bgMusicCooldown = 4.0;
                    return;
                }
            }
            bgMusicCooldown = 0.25;
        }
    }

    public static void playCreditsMusic() {
        synchronized (streamLock) {
            if (activeStream != null) {
                activeStream.close();
                activeStream = null;
                jukeboxPlaying = false;
            }
            File f = new File(SCORE_DIR, "music/end/homecoming.ogg");
            if (f.isFile()) {
                activeStream = OggStream.open(f, false, "alpha.ogg");
                bgMusicCooldown = 6.0;
            }
        }
    }

    private static File pickNextMusic(int dim) {
        ensureMusicScanned();
        if (Settings.selectedMusicTrack != null && !"auto".equals(Settings.selectedMusicTrack)) {
            File fixed = new File(SCORE_DIR, "music/" + Settings.selectedMusicTrack);
            if (fixed.isFile()) return fixed;
        }
        List<File> pool = (dim == 1) ? netherMusic : (dim == 2 ? endMusic : overworldMusic);
        if (pool.isEmpty()) pool = overworldMusic;
        if (pool.isEmpty()) return null;
        List<File> q = (dim == 1) ? netherQueue : (dim == 2 ? endQueue : overworldQueue);
        String last = (dim == 1) ? lastNetherTrack : (dim == 2 ? lastEndTrack : lastOverworldTrack);
        if (q.isEmpty()) {
            q.addAll(pool);
            Collections.shuffle(q, new Random(System.nanoTime() ^ ((long) dim * 0x9E3779B97F4A7C15L)));
            if (q.size() > 1 && q.get(q.size() - 1).getName().equals(last)) {
                Collections.swap(q, 0, q.size() - 1);
            }
        }
        File pick = q.remove(q.size() - 1);
        if (dim == 1) lastNetherTrack = pick.getName();
        else if (dim == 2) lastEndTrack = pick.getName();
        else lastOverworldTrack = pick.getName();
        return pick;
    }

    public static void setDimension(int dim) {
        if (currentDimension == dim) return;
        currentDimension = dim;
        if (Settings.selectedMusicTrack != null && !"auto".equals(Settings.selectedMusicTrack)) return;
        synchronized (streamLock) {
            if (activeStream != null && !activeStream.isRecord) {
                activeStream.close();
                activeStream = null;
                bgMusicCooldown = 2.0 + rnd.nextDouble() * 4.0;
            }
        }
    }

    // Cave & Nether ambience state (shuffled non-repeating bags — never gets stuck on one sound!)
    private static List<File> caveFiles = Collections.emptyList();
    private static List<File> netherAmbFiles = Collections.emptyList();
    private static int[] caveBag = new int[0];
    private static int caveBagPos = 0, lastCaveIdx = -1;
    private static double caveCooldown = 18.0;
    private static double netherAmbCooldown = 20.0;

    public static void init() {
        for (int i = 0; i < voices.length; i++) voices[i] = new Voice();
        ensureMusicScanned();
        caveFiles = scanOggs(new File(SOUNDS_DIR, "ambient/cave"));
        caveBag = new int[caveFiles.size()];
        for (int i = 0; i < caveBag.length; i++) caveBag[i] = i;
        caveBagPos = caveBag.length;
        caveCooldown = 14.0 + rnd.nextDouble() * 14.0;
        netherAmbFiles = scanOggs(new File(SOUNDS_DIR, "ambient/nether/nether_wastes"));
        netherAmbCooldown = 12.0 + rnd.nextDouble() * 18.0;

        // Pre-warm core SFX sets + cave ambience on a background thread so playback is instant!
        Thread loader = new Thread(() -> {
            preloadGroup("step/grass"); preloadGroup("step/stone"); preloadGroup("step/wood");
            preloadGroup("step/sand"); preloadGroup("step/gravel"); preloadGroup("step/cloth"); preloadGroup("step/snow");
            preloadGroup("dig/grass"); preloadGroup("dig/stone"); preloadGroup("dig/wood");
            preloadGroup("dig/sand"); preloadGroup("dig/gravel"); preloadGroup("dig/cloth"); preloadGroup("dig/snow");
            preloadGroup("damage/hit"); preloadGroup("random/eat"); preloadGroup("random/explode");
            preloadGroup("random/glass"); preloadGroup("random/bowhit");
            preloadGroup("entity/player/attack/strong"); preloadGroup("entity/player/attack/crit");
            preloadGroup("entity/player/hurt/fire_hurt");
            preloadGroup("item/bucket/fill_lava"); preloadGroup("item/bucket/empty_lava");
            preloadGroup("item/bucket/fill"); preloadGroup("item/bucket/empty");
            preloadGroup("item/bottle/drink_honey"); preloadGroup("block/honeyblock/slide"); preloadGroup("mob/endermen/portal");
            preloadGroup("mob/endermen/scream"); loadClip("mob/endermen/stare.ogg");
            preloadGroup("entity/endereye/endereye_launch"); preloadGroup("entity/endereye/dead");
            preloadGroup("block/iron_door/open"); preloadGroup("block/iron_door/close");
            preloadGroup("block/wooden_door/open"); preloadGroup("block/wooden_door/close");
            preloadGroup("block/iron_trapdoor/open"); preloadGroup("block/iron_trapdoor/close");
            preloadGroup("block/wooden_trapdoor/open"); preloadGroup("block/wooden_trapdoor/close");
            preloadGroup("mob/villager/idle"); preloadGroup("mob/villager/haggle");
            preloadGroup("mob/villager/yes"); preloadGroup("mob/villager/no"); preloadGroup("mob/villager/hit");
            preloadGroup("mob/zombie_villager/say"); preloadGroup("mob/zombie_villager/hurt");
            preloadGroup("mob/zombie/wood");
            preloadGroup("mob/enderdragon/wings");
            loadClip("mob/villager/death.ogg"); loadClip("mob/zombie_villager/death.ogg");
            loadClip("mob/zombie/infect.ogg"); loadClip("mob/zombie/remedy.ogg"); loadClip("mob/zombie/unfect.ogg");
            loadClip("mob/zombie/woodbreak.ogg");
            loadClip("random/door_open.ogg"); loadClip("random/door_close.ogg");
            loadClip("block/bell/bell_use01.ogg");
            loadClip("random/click.ogg"); loadClip("random/pop.ogg"); loadClip("random/bow.ogg");
            loadClip("random/splash.ogg"); loadClip("random/chestopen.ogg"); loadClip("random/chestclosed.ogg");
            loadClip("random/levelup.ogg"); loadClip("random/orb.ogg"); loadClip("random/drink.ogg");
            loadClip("random/fizz.ogg"); loadClip("random/fuse.ogg"); loadClip("random/burp.ogg");
            loadClip("damage/fallsmall.ogg"); loadClip("damage/fallbig.ogg");
            loadClip("fire/ignite.ogg"); loadClip("portal/portal.ogg");
            loadClip("portal/trigger.ogg"); loadClip("portal/travel.ogg");
            for (File cf : caveFiles) loadFile(cf);
        }, "JavaCraft-SfxPreload");
        loader.setDaemon(true);
        loader.start();

        running = true;
        mixThread = new Thread(Audio::mixLoop, "JavaCraft-Audio");
        mixThread.setDaemon(true);
        mixThread.start();
    }

    public static void shutdown() {
        running = false;
        synchronized (streamLock) {
            if (activeStream != null) { activeStream.close(); activeStream = null; }
            jukeboxPlaying = false;
        }
        if (mixThread != null) {
            try { mixThread.join(400); } catch (InterruptedException ignored) {}
        }
    }

    private static List<File> scanOggs(File dir) {
        if (!dir.isDirectory()) return Collections.emptyList();
        File[] arr = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".ogg"));
        if (arr == null || arr.length == 0) return Collections.emptyList();
        Arrays.sort(arr);
        return Arrays.asList(arr);
    }

    private static List<File> groupFiles(String prefix) {
        return groupCache.computeIfAbsent(prefix, p -> {
            int slash = p.lastIndexOf('/');
            File dir = slash >= 0 ? new File(SOUNDS_DIR, p.substring(0, slash)) : SOUNDS_DIR;
            String base = slash >= 0 ? p.substring(slash + 1) : p;
            if (!dir.isDirectory()) return Collections.emptyList();
            File[] arr = dir.listFiles((d, name) -> {
                String low = name.toLowerCase();
                if (!low.endsWith(".ogg")) return false;
                String stem = low.substring(0, low.length() - 4);
                if (stem.equals(base)) return true;
                if (!stem.startsWith(base)) return false;
                String rest = stem.substring(base.length());
                for (int i = 0; i < rest.length(); i++) if (!Character.isDigit(rest.charAt(i))) return false;
                return !rest.isEmpty();
            });
            if (arr == null || arr.length == 0) return Collections.emptyList();
            Arrays.sort(arr);
            return Arrays.asList(arr);
        });
    }

    private static void preloadGroup(String prefix) {
        for (File f : groupFiles(prefix)) loadFile(f);
    }

    private static SfxClip loadClip(String relPath) {
        File f = new File(SOUNDS_DIR, relPath);
        return loadFile(f);
    }

    private static SfxClip loadFile(File f) {
        if (f == null || !f.exists()) return null;
        String key = f.getPath();
        SfxClip cached = clipCache.get(key);
        if (cached != null) return cached;
        ByteBuffer mem = null;
        ShortBuffer pcm = null;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            byte[] bytes = Files.readAllBytes(f.toPath());
            mem = MemoryUtil.memAlloc(bytes.length);
            mem.put(bytes).flip();
            IntBuffer chBuf = stack.mallocInt(1);
            IntBuffer srBuf = stack.mallocInt(1);
            pcm = STBVorbis.stb_vorbis_decode_memory(mem, chBuf, srBuf);
            if (pcm == null) return null;
            int ch = Math.max(1, chBuf.get(0));
            int sr = Math.max(8000, srBuf.get(0));
            int frames = pcm.limit() / ch;
            float[] mono = new float[frames];
            if (ch == 1) {
                for (int i = 0; i < frames; i++) mono[i] = pcm.get(i) / 32768f;
            } else {
                for (int i = 0; i < frames; i++) {
                    float sum = 0;
                    for (int c = 0; c < ch; c++) sum += pcm.get(i * ch + c);
                    mono[i] = (sum / ch) / 32768f;
                }
            }
            SfxClip clip = new SfxClip(mono, sr);
            clipCache.put(key, clip);
            return clip;
        } catch (Throwable t) {
            return null;
        } finally {
            if (pcm != null) MemoryUtil.memFree(pcm);
            if (mem != null) MemoryUtil.memFree(mem);
        }
    }

    private static void mixLoop() {
        SourceDataLine line = null;
        try {
            AudioFormat fmt = new AudioFormat(RATE, 16, 2, true, false);
            line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt, CHUNK * 4 * 4);
            line.start();

            float[] bufL = new float[CHUNK];
            float[] bufR = new float[CHUNK];
            byte[] outBytes = new byte[CHUNK * 4];
            double chunkSec = CHUNK / (double) RATE;

            while (running) {
                Arrays.fill(bufL, 0f);
                Arrays.fill(bufR, 0f);

                float master = Settings.masterVolume;
                float[] catVol = {
                        Settings.blockVolume * master,
                        Settings.hostileVolume * master,
                        Settings.friendlyVolume * master,
                        Settings.playerVolume * master,
                        Settings.ambientVolume * master,
                        Settings.weatherVolume * master,
                        Settings.recordsVolume * master,
                        Settings.voiceVolume * master
                };

                // 1. Mix active SFX voices
                synchronized (voices) {
                    for (Voice v : voices) {
                        if (!v.active) continue;
                        SfxClip clip = v.clip;
                        float[] d = clip.samples;
                        int len = d.length;
                        float vol = v.vol * catVol[v.cat];
                        double pos = v.pos;
                        float spd = v.speed * clip.rateRatio;
                        if (!(spd > 0f) || !(pos >= 0.0 && pos < len - 1) || !Float.isFinite(vol)) {
                            v.active = false;
                            continue;
                        }
                        for (int i = 0; i < CHUNK; i++) {
                            if (v == wingWind && pos >= len-1) pos %= len-1;
                            int idx = (int) pos;
                            if (idx < 0 || idx >= len - 1) { v.active = false; break; }
                            float frac = (float) (pos - idx);
                            float s = (d[idx] + (d[idx + 1] - d[idx]) * frac) * vol;
                            bufL[i] += s * v.panL;
                            bufR[i] += s * v.panR;
                            pos += spd;
                        }
                        v.pos = v == wingWind ? pos % (len-1) : pos;
                    }
                }

                // 2. Stream either 3D Jukebox Music Disc OR Non-Repeating Dimension Background Music (never overlapping!)
                float musVol = Settings.musicVolume * master;
                synchronized (streamLock) {
                    if (activeStream != null) {
                        if (activeStream.isRecord) {
                            float baseSv = Settings.recordsVolume * master;
                            double dx = (activeJukeboxX + 0.5) - lisX, dy = (activeJukeboxY + 0.5) - lisY, dz = (activeJukeboxZ + 0.5) - lisZ;
                            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                            float atten = dist >= 64.0 ? 0f : (dist <= 2.0 ? 1.0f : (float) Math.pow(Math.max(0.0, 1.0 - (dist - 2.0) / 62.0), 1.5));
                            float pan = 0f;
                            if (dist > 0.4) {
                                double rx = Math.cos(lisYaw), rz = -Math.sin(lisYaw);
                                pan = (float) Math.max(-0.85, Math.min(0.85, (dx * rx + dz * rz) / dist));
                            }
                            float pL = (float) Math.sqrt(Math.max(0.05, 0.5 - pan * 0.45)) * 1.15f;
                            float pR = (float) Math.sqrt(Math.max(0.05, 0.5 + pan * 0.45)) * 1.15f;
                            activeStream.mixInto(bufL, bufR, baseSv * atten * pL, baseSv * atten * pR);
                        } else {
                            activeStream.mixInto(bufL, bufR, musVol * 0.75f);
                        }
                        if (activeStream.eof) {
                            boolean wasRec = activeStream.isRecord;
                            activeStream.close();
                            activeStream = null;
                            if (wasRec) jukeboxPlaying = false;
                            // Wait 30..120 seconds between varied background tracks
                            bgMusicCooldown = 30.0 + rnd.nextDouble() * 90.0;
                        }
                    } else if (musVol > 0.005f) {
                        bgMusicCooldown -= chunkSec;
                        if (bgMusicCooldown <= 0) {
                            File f = pickNextMusic(currentDimension);
                            if (f != null) {
                                String label = f.getName();
                                activeStream = OggStream.open(f, false, label);
                            }
                            if (activeStream == null) bgMusicCooldown = 10.0;
                        }
                    }
                }

                // Soft limiter + 16-bit LE PCM output
                for (int i = 0; i < CHUNK; i++) {
                    int il = (int) (Math.tanh(bufL[i]) * 31000.0);
                    int ir = (int) (Math.tanh(bufR[i]) * 31000.0);
                    outBytes[i * 4] = (byte) (il & 0xFF);
                    outBytes[i * 4 + 1] = (byte) ((il >> 8) & 0xFF);
                    outBytes[i * 4 + 2] = (byte) (ir & 0xFF);
                    outBytes[i * 4 + 3] = (byte) ((ir >> 8) & 0xFF);
                }
                line.write(outBytes, 0, outBytes.length);
            }
        } catch (Throwable ignored) {
        } finally {
            running = false;
            synchronized (streamLock) {
                if (activeStream != null) { activeStream.close(); activeStream = null; }
                jukeboxPlaying = false;
            }
            if (line != null) {
                try { line.stop(); line.close(); } catch (Throwable ignored) {}
            }
        }
    }

    private static void playClip(SfxClip clip, float vol, float pitchMin, float pitchMax, int cat) {
        playClipPan(clip, vol, pitchMin, pitchMax, cat, (rnd.nextFloat() - 0.5f) * 0.14f);
    }

    /** True 3D spatial sound attenuation (reference distance 2.0, smooth rolloff to maxDist) + stereo left/right panning! */
    private static void playClip3D(SfxClip clip, float vol, float pitchMin, float pitchMax, int cat,
                                   double sx, double sy, double sz, float maxDist) {
        if (!running || clip == null || Settings.masterVolume <= 0.001f) return;
        double dx = sx - lisX, dy = sy - lisY, dz = sz - lisZ;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist >= maxDist) return;
        float atten = (dist <= 1.5) ? 1.0f : (float) Math.pow(Math.max(0.0, 1.0 - (dist - 1.5) / Math.max(1.0, maxDist - 1.5)), 1.65);
        if (atten <= 0.01f) return;
        // Listener right vector = (cos(yaw), 0, -sin(yaw))
        float pan = 0f;
        if (dist > 0.4) {
            double rx = Math.cos(lisYaw), rz = -Math.sin(lisYaw);
            pan = (float) Math.max(-0.85, Math.min(0.85, (dx * rx + dz * rz) / dist));
        }
        playClipPan(clip, vol * atten, pitchMin, pitchMax, cat, pan);
    }

    private static void playClipPan(SfxClip clip, float vol, float pitchMin, float pitchMax, int cat, float pan) {
        if (!running || clip == null || Settings.masterVolume <= 0.001f
                || !Float.isFinite(vol) || vol <= 0.005f
                || !Float.isFinite(pitchMin) || !Float.isFinite(pitchMax) || !Float.isFinite(pan)) return;
        float speed = pitchMin + rnd.nextFloat() * (pitchMax - pitchMin);
        if (!(speed > 0f) || !Float.isFinite(speed)) return;
        float pL = (float) Math.sqrt(Math.max(0.05, 0.5 - pan * 0.45)) * 1.15f;
        float pR = (float) Math.sqrt(Math.max(0.05, 0.5 + pan * 0.45)) * 1.15f;
        synchronized (voices) {
            for (Voice v : voices) {
                if (!v.active) {
                    v.clip = clip; v.pos = 0; v.speed = speed; v.vol = vol; v.cat = cat;
                    v.panL = pL; v.panR = pR;
                    v.active = true;
                    return;
                }
            }
        }
    }

    private static void playFile(String relPath, float vol, float pMin, float pMax, int cat) {
        if (!running || Settings.masterVolume <= 0.001f) return;
        SfxClip c = loadClip(relPath);
        if (c != null) playClip(c, vol, pMin, pMax, cat);
    }

    public static void playFile3D(String relPath, float vol, float pMin, float pMax, int cat,
                                  double x, double y, double z, float maxDist) {
        if (!running || Settings.masterVolume <= 0.001f) return;
        SfxClip c = loadClip(relPath);
        if (c != null) playClip3D(c, vol, pMin, pMax, cat, x, y, z, maxDist);
    }

    private static void playGroup(String prefix, float vol, float pMin, float pMax, int cat) {
        if (!running || Settings.masterVolume <= 0.001f) return;
        List<File> list = groupFiles(prefix);
        if (list.isEmpty()) return;
        File pick = list.get(rnd.nextInt(list.size()));
        SfxClip c = loadFile(pick);
        if (c != null) playClip(c, vol, pMin, pMax, cat);
    }

    public static void playGroup3D(String prefix, float vol, float pMin, float pMax, int cat,
                                   double x, double y, double z, float maxDist) {
        if (!running || Settings.masterVolume <= 0.001f) return;
        List<File> list = groupFiles(prefix);
        if (list.isEmpty()) return;
        File pick = list.get(rnd.nextInt(list.size()));
        SfxClip c = loadFile(pick);
        if (c != null) playClip3D(c, vol, pMin, pMax, cat, x, y, z, maxDist);
    }

    // ------------------------------------------------------------------ Jukebox & Cave Ambience API
    public static boolean playRecord(String discKey, int x, int y, int z) {
        File f = new File(SCORE_DIR, "records/" + discKey + ".ogg");
        if (!f.exists()) return false;
        OggStream ns = OggStream.open(f, true, discKey);
        if (ns == null) return false;
        synchronized (streamLock) {
            if (activeStream != null) activeStream.close();
            activeStream = ns;
            activeJukeboxX = x; activeJukeboxY = y; activeJukeboxZ = z;
            jukeboxPlaying = true;
        }
        return true;
    }

    public static void stopRecordIfAt(int x, int y, int z) {
        synchronized (streamLock) {
            if (jukeboxPlaying && activeJukeboxX == x && activeJukeboxY == y && activeJukeboxZ == z) {
                if (activeStream != null) { activeStream.close(); activeStream = null; }
                jukeboxPlaying = false;
                bgMusicCooldown = 30.0 + rnd.nextDouble() * 90.0;
            }
        }
    }

    public static void stopRecord() {
        synchronized (streamLock) {
            if (jukeboxPlaying) {
                if (activeStream != null) { activeStream.close(); activeStream = null; }
                jukeboxPlaying = false;
                bgMusicCooldown = 30.0 + rnd.nextDouble() * 90.0;
            }
        }
    }

    public static void stopAllSounds() {
        synchronized (voices) {
            wingWind = null;
            for (Voice v : voices) { v.active = false; v.clip = null; }
        }
        synchronized (streamLock) {
            if (activeStream != null) { activeStream.close(); activeStream = null; }
            jukeboxPlaying = false;
            bgMusicCooldown = 30.0 + rnd.nextDouble() * 90.0;
        }
    }

    public static boolean playSoundByKey(String key, double x, double y, double z, float vol, float pitch) {
        if (key == null || key.isEmpty()) return false;
        if (!Float.isFinite(vol) || !Float.isFinite(pitch)
                || !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return false;
        String k = key.toLowerCase(Locale.ROOT).trim();
        if (k.startsWith("minecraft:")) k = k.substring(10);
        if (k.startsWith("sounds/")) k = k.substring(7);
        if (k.endsWith(".ogg")) k = k.substring(0, k.length() - 4);
        String slash = k.replace('.', '/');
        String[] candidates = {
                slash,
                slash.replace("entity/experience_orb/pickup", "random/orb"),
                slash.replace("entity/player/levelup", "random/levelup"),
                slash.replace("entity/generic/explode", "random/explode"),
                slash.replace("entity/arrow/shoot", "random/bow"),
                slash.replace("entity/arrow/hit", "random/bowhit"),
                slash.replace("entity/enderman/", "mob/endermen/"),
                slash.replace("block/note_block/", "note/"),
                slash.replace("entity/player/hurt", "damage/hit"),
                slash.replace("block/anvil/use", "random/anvil_use"),
                slash.replace("block/anvil/land", "random/anvil_land"),
                slash.replace("block/chest/open", "random/chestopen"),
                slash.replace("block/chest/close", "random/chestclosed"),
                slash.replace("entity/fishing_bobber/splash", "random/splash"),
                slash.replace("ui/toast/challenge_complete", "random/levelup")
        };
        float p = Math.max(0.5f, Math.min(2.0f, pitch));
        float v = Math.max(0.05f, Math.min(2.0f, vol));
        for (String c : candidates) {
            if (!groupFiles(c).isEmpty()) {
                playGroup3D(c, v, p, p, CAT_MASTER_OR_PLAYER(c), x, y, z, 32f);
                return true;
            }
            if (new File(SOUNDS_DIR, c + ".ogg").exists()) {
                playFile3D(c + ".ogg", v, p, p, CAT_MASTER_OR_PLAYER(c), x, y, z, 32f);
                return true;
            }
            if (c.endsWith(".ogg") && new File(SOUNDS_DIR, c).exists()) {
                playFile3D(c, v, p, p, CAT_MASTER_OR_PLAYER(c), x, y, z, 32f);
                return true;
            }
        }
        return false;
    }

    private static int CAT_MASTER_OR_PLAYER(String path) {
        if (path.startsWith("block/") || path.startsWith("dig/") || path.startsWith("step/")) return CAT_BLOCK;
        if (path.startsWith("mob/") || path.startsWith("entity/")) return CAT_HOSTILE;
        if (path.startsWith("ambient/")) return CAT_AMBIENT;
        return CAT_PLAYER;
    }

    public static int caveSoundCount() { return caveFiles.size(); }

    /** Called every frame in-game: plays authentic shuffled ambient/cave/*.ogg underground/in darkness, or Nether ambience in Nether! */
    public static void tickAmbience(float dt, int skyLight, double playerY, int dimension) {
        if (!running) return;
        if (dimension == 1) {
            if (netherAmbFiles.isEmpty()) return;
            netherAmbCooldown -= dt;
            if (netherAmbCooldown <= 0) {
                netherAmbCooldown = 22.0 + rnd.nextDouble() * 34.0;
                File pick = netherAmbFiles.get(rnd.nextInt(netherAmbFiles.size()));
                if (pick.getName().contains("ambience")) return; // Skip 2MB continuous loop file in one-shot voice
                Thread t = new Thread(() -> {
                    SfxClip clip = loadFile(pick);
                    if (clip != null) playClip(clip, 0.58f, 0.94f, 1.06f, CAT_AMBIENT);
                }, "JavaCraft-NetherAmb");
                t.setDaemon(true);
                t.start();
            }
            return;
        }
        if (caveFiles.isEmpty()) return;
        boolean inCave = (skyLight <= 3) || (skyLight <= 6 && playerY < 54.0);
        if (!inCave) {
            // Gently recover cooldown on sunlit surface so entering a cave soon triggers eerie ambience (12..24s)
            if (caveCooldown < 12.0) caveCooldown = 12.0 + rnd.nextDouble() * 12.0;
            return;
        }
        caveCooldown -= (dt / 3.0) * (skyLight == 0 ? 1.35 : 1.0);
        if (caveCooldown <= 0) {
            caveCooldown = 24.0 + rnd.nextDouble() * 34.0;
            if (caveBagPos >= caveBag.length) {
                for (int i = caveBag.length - 1; i > 0; i--) {
                    int j = rnd.nextInt(i + 1);
                    int tmp = caveBag[i]; caveBag[i] = caveBag[j]; caveBag[j] = tmp;
                }
                if (caveBag.length > 1 && caveBag[0] == lastCaveIdx) {
                    int tmp = caveBag[0]; caveBag[0] = caveBag[1]; caveBag[1] = tmp;
                }
                caveBagPos = 0;
            }
            int idx = caveBag[caveBagPos++];
            lastCaveIdx = idx;
            File pick = caveFiles.get(idx);
            SfxClip cached = clipCache.get(pick.getPath());
            if (cached != null) {
                playClip(cached, 0.80f, 0.94f, 1.05f, CAT_AMBIENT);
            } else {
                Thread t = new Thread(() -> {
                    SfxClip clip = loadFile(pick);
                    if (clip != null) playClip(clip, 0.80f, 0.94f, 1.05f, CAT_AMBIENT);
                }, "JavaCraft-CaveAmb");
                t.setDaemon(true);
                t.start();
            }
        }
    }

    // ------------------------------------------------------------------ Material Routing & Genuine Per-Block Minecraft 1.21.1 SFX
    private static final class BlockSound {
        final String key, breakGrp, placeGrp, stepGrp;
        final float pitch;
        BlockSound(String key, String breakGrp, String placeGrp, String stepGrp, float pitch) {
            this.key = key; this.breakGrp = breakGrp; this.placeGrp = placeGrp; this.stepGrp = stepGrp; this.pitch = pitch;
        }
    }

    private static final BlockSound BS_GRASS = new BlockSound("grass", "dig/grass", "dig/grass", "step/grass", 1.0f);
    private static final BlockSound BS_GRAVEL = new BlockSound("gravel", "dig/gravel", "dig/gravel", "step/gravel", 1.0f);
    private static final BlockSound BS_SAND = new BlockSound("sand", "dig/sand", "dig/sand", "step/sand", 1.0f);
    private static final BlockSound BS_SNOW = new BlockSound("snow", "dig/snow", "dig/snow", "step/snow", 1.0f);
    private static final BlockSound BS_WOOL = new BlockSound("cloth", "dig/cloth", "dig/cloth", "step/cloth", 1.0f);
    private static final BlockSound BS_WOOD = new BlockSound("wood", "dig/wood", "dig/wood", "step/wood", 1.0f);
    private static final BlockSound BS_STONE = new BlockSound("stone", "dig/stone", "dig/stone", "step/stone", 1.0f);
    private static final BlockSound BS_GLASS = new BlockSound("glass", "random/glass", "dig/stone", "step/stone", 1.0f);
    private static final BlockSound BS_METAL = new BlockSound("metal", "dig/stone", "dig/stone", "step/stone", 1.5f);
    private static final BlockSound BS_COPPER = new BlockSound("copper", "block/copper/break", "block/copper/break", "block/copper/step", 1.0f);
    private static final BlockSound BS_DEEPSLATE = new BlockSound("deepslate", "block/deepslate/break", "block/deepslate/place", "block/deepslate/step", 1.0f);
    private static final BlockSound BS_TUFF = new BlockSound("tuff", "block/tuff/break", "block/tuff/break", "block/tuff/step", 1.0f);
    private static final BlockSound BS_CALCITE = new BlockSound("calcite", "block/calcite/break", "block/calcite/place", "block/calcite/step", 1.0f);
    private static final BlockSound BS_DRIPSTONE = new BlockSound("dripstone", "block/dripstone/break", "block/dripstone/break", "block/dripstone/step", 1.0f);
    private static final BlockSound BS_ANCIENT_DEBRIS = new BlockSound("ancient_debris", "block/ancient_debris/break", "block/ancient_debris/break", "block/basalt/step", 1.0f);
    private static final BlockSound BS_NETHERRACK = new BlockSound("netherrack", "block/netherrack/break", "block/netherrack/break", "block/netherrack/step", 1.0f);
    private static final BlockSound BS_NETHER_ORE = new BlockSound("nether_ore", "block/nether_ore/break", "block/nether_ore/break", "block/nether_ore/step", 1.0f);
    private static final BlockSound BS_NETHER_BRICKS = new BlockSound("nether_bricks", "block/nether_bricks/break", "block/nether_bricks/break", "block/nether_bricks/step", 1.0f);
    private static final BlockSound BS_BASALT = new BlockSound("basalt", "block/basalt/break", "block/basalt/break", "block/basalt/step", 1.0f);
    private static final BlockSound BS_NYLIUM = new BlockSound("nylium", "block/nylium/break", "block/nylium/break", "block/nylium/step", 1.0f);
    private static final BlockSound BS_STEM = new BlockSound("stem", "block/stem/break", "block/stem/break", "block/stem/step", 1.1f);
    private static final BlockSound BS_WART_BLOCK = new BlockSound("wart_block", "block/netherwart/break", "block/netherwart/break", "block/netherwart/step", 1.0f);
    private static final BlockSound BS_SHROOMLIGHT = new BlockSound("shroomlight", "block/shroomlight/break", "block/shroomlight/break", "block/shroomlight/step", 1.0f);
    private static final BlockSound BS_FUNGUS = new BlockSound("fungus", "block/fungus/break", "block/fungus/break", "block/roots/step", 1.0f);
    private static final BlockSound BS_SOUL_SAND = new BlockSound("soul_sand", "block/soul_sand/break", "block/soul_sand/break", "block/soul_sand/step", 1.0f);
    private static final BlockSound BS_SOUL_SOIL = new BlockSound("soul_soil", "block/soul_soil/break", "block/soul_soil/break", "block/soul_soil/step", 1.0f);
    private static final BlockSound BS_LANTERN = new BlockSound("lantern", "block/lantern/break", "block/lantern/place", "block/lantern/break", 1.0f);
    private static final BlockSound BS_CHERRY_WOOD = new BlockSound("cherry_wood", "block/cherry_wood/break", "block/cherry_wood/break", "block/cherry_wood/step", 1.0f);
    private static final BlockSound BS_CHERRY_LEAVES = new BlockSound("cherry_leaves", "block/cherry_leaves/break", "block/cherry_leaves/break", "block/cherry_leaves/step", 1.0f);
    private static final BlockSound BS_MUD = new BlockSound("mud", "block/mud/break", "block/mud/break", "block/mud/step", 1.0f);
    private static final BlockSound BS_MOSS = new BlockSound("moss", "block/moss/break", "block/moss/break", "block/moss/step", 1.0f);
    private static final BlockSound BS_SCULK = new BlockSound("sculk", "block/sculk/break", "block/sculk/place", "block/sculk/step", 1.0f);
    private static final BlockSound BS_LILY_PAD = new BlockSound("lily_pad", "dig/grass", "block/waterlily/place", "step/grass", 1.0f);
    private static final BlockSound BS_CROP = new BlockSound("crop", "item/plant/crop", "item/plant/crop", "step/grass", 1.0f);
    private static final BlockSound BS_AMETHYST = new BlockSound("amethyst", "block/amethyst/break", "block/amethyst/place", "block/amethyst/step", 1.0f);
    private static final BlockSound BS_AMETHYST_CLUSTER = new BlockSound("amethyst_cluster", "block/amethyst_cluster/break", "block/amethyst_cluster/place", "block/amethyst/step", 1.0f);
    private static final BlockSound BS_SCULK_CATALYST = new BlockSound("sculk_catalyst", "block/sculk_catalyst/break", "block/sculk_catalyst/place", "block/sculk_catalyst/step", 1.0f);
    private static final BlockSound BS_SCULK_SENSOR = new BlockSound("sculk_sensor", "block/sculk_sensor/break", "block/sculk_sensor/place", "block/sculk/step", 1.0f);
    private static final BlockSound BS_SCULK_SHRIEKER = new BlockSound("sculk_shrieker", "block/sculk_shrieker/break", "block/sculk_shrieker/place", "block/sculk/step", 1.0f);
    private static final BlockSound BS_MANGROVE_ROOTS = new BlockSound("mangrove_roots", "block/mangrove_roots/break", "block/mangrove_roots/break", "block/mangrove_roots/step", 1.0f);
    private static final BlockSound BS_MUDDY_MANGROVE_ROOTS = new BlockSound("muddy_mangrove_roots", "block/muddy_mangrove_roots/break", "block/muddy_mangrove_roots/break", "block/muddy_mangrove_roots/step", 1.0f);
    private static final BlockSound BS_AZALEA = new BlockSound("azalea", "block/azalea/break", "block/azalea/break", "block/azalea/step", 1.0f);
    private static final BlockSound BS_CAVE_VINES = new BlockSound("cave_vines", "block/cave_vines/break", "block/cave_vines/break", "block/azalea/step", 1.0f);
    private static final BlockSound BS_VINE = new BlockSound("vine", "block/vine/break", "block/vine/break", "block/vine/climb", 1.0f);
    private static final BlockSound BS_COBWEB = new BlockSound("cobweb", "block/cobweb/break", "block/cobweb/break", "block/cobweb/step", 1.0f);
    private static final BlockSound BS_SWEET_BERRY = new BlockSound("sweet_berry_bush", "block/sweet_berry_bush/break", "block/sweet_berry_bush/place", "step/grass", 1.0f);
    private static final BlockSound BS_SUSPICIOUS_SAND = new BlockSound("suspicious_sand", "block/suspicious_sand/break", "block/suspicious_sand/place", "block/suspicious_sand/step", 1.0f);
    private static final BlockSound BS_SLIME = new BlockSound("slime", "mob/slime/big", "mob/slime/big", "mob/slime/small", 1.0f);
    private static final BlockSound BS_HONEY = new BlockSound("honey", "block/honeyblock/break", "block/honeyblock/break", "block/honeyblock/step", 1.0f);
    private static final BlockSound BS_TARGET = new BlockSound("target", "block/roots/break", "block/scaffold/place", "block/roots/step", 0.94f);
    private static final BlockSound BS_ANVIL = new BlockSound("anvil", "dig/stone", "random/anvil_land", "step/stone", 1.4f);
    private static final BlockSound BS_WET_GRASS = new BlockSound("wet_grass", "dig/wet_grass", "dig/wet_grass", "step/wet_grass", 1.0f);
    private static final BlockSound BS_POWDER_SNOW = new BlockSound("powder_snow", "block/powder_snow/break", "block/powder_snow/break", "block/powder_snow/step", 1.0f);
    private static final BlockSound BS_CHAIN = new BlockSound("chain", "block/chain/break", "block/chain/break", "block/chain/step", 1.0f);
    private static final BlockSound BS_CANDLE = new BlockSound("candle", "block/candle/break", "block/candle/break", "block/candle/step", 1.0f);
    private static final BlockSound BS_SCAFFOLDING = new BlockSound("scaffolding", "block/scaffold/place", "block/scaffold/place", "step/scaffold", 1.0f);
    private static final BlockSound BS_DECORATED_POT = new BlockSound("decorated_pot", "block/decorated_pot/break", "block/decorated_pot/break", "block/decorated_pot/step", 1.0f);
    private static final BlockSound BS_AZALEA_LEAVES = new BlockSound("azalea_leaves", "block/azalea_leaves/break", "block/azalea_leaves/break", "block/azalea_leaves/step", 1.0f);
    private static final BlockSound BS_ROOTED_DIRT = new BlockSound("rooted_dirt", "block/rooted_dirt/break", "block/rooted_dirt/break", "block/rooted_dirt/step", 1.0f);
    private static final BlockSound BS_SUSPICIOUS_GRAVEL = new BlockSound("suspicious_gravel", "block/suspicious_gravel/break", "block/suspicious_gravel/place", "block/suspicious_gravel/step", 1.0f);
    private static final BlockSound BS_CORAL = new BlockSound("coral", "dig/coral", "dig/coral", "step/coral", 1.0f);
    private static final BlockSound BS_SPONGE = new BlockSound("sponge", "block/sponge/break", "block/sponge/break", "block/sponge/step", 1.0f);
    private static final BlockSound BS_WET_SPONGE = new BlockSound("wet_sponge", "block/sponge/wet_sponge/break", "block/sponge/wet_sponge/break", "block/sponge/wet_sponge/step", 1.0f);
    private static final BlockSound BS_FROGLIGHT = new BlockSound("froglight", "block/froglight/break", "block/froglight/break", "block/froglight/step", 1.0f);
    private static final BlockSound BS_NETHER_WART_CROP = new BlockSound("nether_wart", "block/netherwart/break", "item/plant/netherwart", "block/netherwart/step", 1.0f);
    private static final BlockSound BS_SPORE_BLOSSOM = new BlockSound("spore_blossom", "block/spore_blossom/break", "block/spore_blossom/break", "block/spore_blossom/step", 1.0f);
    private static final BlockSound BS_HANGING_ROOTS = new BlockSound("hanging_roots", "block/hanging_roots/break", "block/hanging_roots/break", "block/hanging_roots/step", 1.0f);
    private static final BlockSound BS_BIG_DRIPLEAF = new BlockSound("big_dripleaf", "block/big_dripleaf/break", "block/big_dripleaf/break", "block/big_dripleaf/step", 1.0f);
    private static final BlockSound BS_SCULK_VEIN = new BlockSound("sculk_vein", "block/sculk_vein/break", "block/sculk_vein/break", "block/sculk/step", 1.0f);
    private static final BlockSound BS_TURTLE_EGG = new BlockSound("turtle_egg", "mob/turtle/egg/egg_break", "dig/stone", "step/stone", 1.0f);
    private static final BlockSound BS_HEAVY_CORE = new BlockSound("heavy_core", "block/heavy_core/break", "block/heavy_core/break", "block/heavy_core/step", 1.0f);
    private static final BlockSound BS_TRIAL_SPAWNER = new BlockSound("trial_spawner", "block/trial_spawner/break", "block/trial_spawner/place", "block/trial_spawner/step", 1.0f);
    private static final BlockSound BS_VAULT = new BlockSound("vault", "block/vault/break", "block/vault/place", "block/vault/step", 1.0f);
    private static final BlockSound BS_DEEPSLATE_BRICKS = new BlockSound("deepslate_bricks", "block/deepslate/break", "block/deepslate_bricks/place", "block/deepslate_bricks/step", 1.0f);
    private static final BlockSound BS_TUFF_BRICKS = new BlockSound("tuff_bricks", "block/tuff/break", "block/tuff_bricks/place", "block/tuff_bricks/step", 1.0f);
    private static final BlockSound BS_MUD_BRICKS = new BlockSound("mud_bricks", "block/mud_bricks/break", "block/mud_bricks/break", "block/mud_bricks/step", 1.0f);
    private static final BlockSound BS_PACKED_MUD = new BlockSound("packed_mud", "block/packed_mud/break", "block/packed_mud/break", "block/packed_mud/step", 1.0f);
    private static final BlockSound BS_NETHERITE = new BlockSound("netherite", "block/netherite/break", "block/netherite/break", "block/netherite/step", 1.0f);
    private static final BlockSound BS_BONE_BLOCK = new BlockSound("bone_block", "block/bone_block/break", "block/bone_block/break", "block/bone_block/step", 1.0f);
    private static final BlockSound BS_COPPER_GRATE = new BlockSound("copper_grate", "block/copper_grate/break", "block/copper_grate/break", "block/copper_grate/step", 1.0f);
    private static final BlockSound BS_COPPER_BULB = new BlockSound("copper_bulb", "block/copper_bulb/break", "block/copper_bulb/place", "block/copper_bulb/step", 1.0f);
    private static final BlockSound BS_CHISELED_BOOKSHELF = new BlockSound("chiseled_bookshelf", "block/chiseled_bookshelf/break", "block/chiseled_bookshelf/break", "block/chiseled_bookshelf/step", 1.0f);
    private static final BlockSound BS_BAMBOO_WOOD = new BlockSound("bamboo_wood", "block/bamboo_wood/break", "block/bamboo_wood/break", "block/bamboo_wood/step", 1.0f);
    private static final BlockSound BS_NETHER_WOOD = new BlockSound("nether_wood", "block/nether_wood/break", "block/nether_wood/break", "block/nether_wood/step", 1.0f);
    private static final BlockSound BS_BAMBOO = new BlockSound("bamboo", "block/bamboo/place", "block/bamboo/place", "block/bamboo/step", 1.0f);
    private static final BlockSound BS_LODESTONE = new BlockSound("lodestone", "block/lodestone/place", "block/lodestone/place", "block/netherite/step", 1.0f);
    private static final BlockSound BS_LADDER = new BlockSound("ladder", "dig/wood", "dig/wood", "step/ladder", 1.0f);
    private static final BlockSound BS_SPAWNER = new BlockSound("spawner", "block/spawner/break", "block/spawner/break", "block/spawner/step", 1.0f);
    private static final BlockSound BS_WATER = new BlockSound("water", "liquid/splash", "liquid/splash", "liquid/swim", 0.78f);
    private static final BlockSound BS_LAVA = new BlockSound("lava", "liquid/lava", "liquid/lava", "liquid/lava", 1.0f);
    private static final BlockSound BS_FIRE = new BlockSound("fire", "fire/ignite", "fire/ignite", "fire/fire", 1.0f);

    static String blockSoundKey(int id) {
        return blockSound(id).key;
    }

    private static BlockSound blockSound(int id) {
        if (Block.isBed(id)) return BS_WOOL;
        if (Block.isCarpet(id)) return id == Block.MOSS_CARPET ? BS_MOSS : BS_WOOL;
        if (id >= Block.ORANGE_WOOL && id < Block.WHITE_CARPET) return BS_WOOL;
        if (id >= Block.ORANGE_CONCRETE_POWDER && id < Block.WHITE_STAINED_GLASS) return BS_SAND;
        if (id >= Block.WHITE_STAINED_GLASS && id <= Block.WHITE_STAINED_GLASS_PANE + 15) return BS_GLASS;
        if (Block.isCandle(id)) return BS_CANDLE;
        if (Block.isShulkerBox(id)) return BS_STONE;
        if (id >= Block.TUBE_CORAL_BLOCK && id <= Block.HORN_CORAL_BLOCK) return BS_CORAL;
        switch (id) {
            case Block.GLASS: case Block.ICE: case Block.PACKED_ICE: case Block.BLUE_ICE:
            case Block.GLOWSTONE: case Block.NETHER_PORTAL: case Block.END_PORTAL:
            case Block.END_GATEWAY: case Block.END_PORTAL_FRAME:
            case Block.REDSTONE_LAMP: case Block.LIT_REDSTONE_LAMP:
            case Block.BEACON: case Block.CONDUIT: case Block.SEA_LANTERN: case Block.FROSTED_ICE:
                return BS_GLASS;
            case Block.IRON_BLOCK: case Block.GOLD_BLOCK: case Block.DIAMOND_BLOCK:
            case Block.EMERALD_BLOCK: case Block.BELL: case Block.IRON_BARS:
            case Block.IRON_DOOR: case Block.IRON_TRAPDOOR: case Block.RAIL:
            case Block.CAULDRON: case Block.HOPPER:
            case Block.POWERED_RAIL: case Block.DETECTOR_RAIL: case Block.ACTIVATOR_RAIL:
            case Block.LIGHT_WEIGHTED_PRESSURE_PLATE: case Block.HEAVY_WEIGHTED_PRESSURE_PLATE:
                return BS_METAL;
            case Block.COPPER_BLOCK: case Block.LIGHTNING_ROD:
            case Block.EXPOSED_COPPER: case Block.WEATHERED_COPPER:
            case Block.OXIDIZED_COPPER: case Block.CUT_COPPER:
                return BS_COPPER;
            case Block.CHAIN:
                return BS_CHAIN;
            case Block.SCAFFOLDING:
                return BS_SCAFFOLDING;
            case Block.DECORATED_POT:
                return BS_DECORATED_POT;
            case Block.HEAVY_CORE_BLK:
                return BS_HEAVY_CORE;
            case Block.TRIAL_SPAWNER:
                return BS_TRIAL_SPAWNER;
            case Block.VAULT:
                return BS_VAULT;
            case Block.LODESTONE:
                return BS_LODESTONE;
            case Block.COPPER_GRATE:
                return BS_COPPER_GRATE;
            case Block.COPPER_BULB:
                return BS_COPPER_BULB;
            case Block.NETHERITE_BLOCK:
                return BS_NETHERITE;
            case Block.BONE_BLOCK:
                return BS_BONE_BLOCK;
            case Block.MUD_BRICKS:
                return BS_MUD_BRICKS;
            case Block.PACKED_MUD:
                return BS_PACKED_MUD;
            case Block.ROOTED_DIRT:
                return BS_ROOTED_DIRT;
            case Block.SUSPICIOUS_GRAVEL:
                return BS_SUSPICIOUS_GRAVEL;
            case Block.SPONGE:
                return BS_SPONGE;
            case Block.WET_SPONGE:
                return BS_WET_SPONGE;
            case Block.OCHRE_FROGLIGHT: case Block.VERDANT_FROGLIGHT: case Block.PEARLESCENT_FROGLIGHT:
                return BS_FROGLIGHT;
            case Block.HONEYCOMB_BLOCK:
                return BS_CORAL;
            case Block.SPORE_BLOSSOM:
                return BS_SPORE_BLOSSOM;
            case Block.HANGING_ROOTS:
                return BS_HANGING_ROOTS;
            case Block.BIG_DRIPLEAF:
                return BS_BIG_DRIPLEAF;
            case Block.SEA_PICKLE:
                return BS_SLIME;
            case Block.SCULK_VEIN:
                return BS_SCULK_VEIN;
            case Block.TURTLE_EGG_BLK:
                return BS_TURTLE_EGG;
            case Block.CHISELED_BOOKSHELF:
                return BS_CHISELED_BOOKSHELF;
            case Block.AMETHYST_BLOCK: case Block.BUDDING_AMETHYST:
                return BS_AMETHYST;
            case Block.AMETHYST_CLUSTER:
                return BS_AMETHYST_CLUSTER;
            case Block.SMOOTH_BASALT:
                return BS_BASALT;
            case Block.DEEPSLATE: case Block.COBBLED_DEEPSLATE:
            case Block.DEEPSLATE_COAL_ORE: case Block.DEEPSLATE_COPPER_ORE: case Block.DEEPSLATE_IRON_ORE:
            case Block.DEEPSLATE_GOLD_ORE: case Block.DEEPSLATE_REDSTONE_ORE: case Block.DEEPSLATE_LAPIS_ORE:
            case Block.DEEPSLATE_DIAMOND_ORE: case Block.DEEPSLATE_EMERALD_ORE:
            case Block.POLISHED_DEEPSLATE: case Block.CHISELED_DEEPSLATE: case Block.REINFORCED_DEEPSLATE:
                return BS_DEEPSLATE;
            case Block.DEEPSLATE_BRICKS: case Block.DEEPSLATE_TILES:
            case Block.DEEPSLATE_BRICK_STAIRS: case Block.DEEPSLATE_BRICK_SLAB: case Block.DEEPSLATE_BRICK_WALL:
                return BS_DEEPSLATE_BRICKS;
            case Block.TUFF:
                return BS_TUFF;
            case Block.TUFF_BRICKS:
                return BS_TUFF_BRICKS;
            case Block.CALCITE:
                return BS_CALCITE;
            case Block.DRIPSTONE_BLOCK: case Block.POINTED_DRIPSTONE:
                return BS_DRIPSTONE;
            case Block.ANCIENT_DEBRIS:
                return BS_ANCIENT_DEBRIS;
            case Block.NETHERRACK:
                return BS_NETHERRACK;
            case Block.NETHER_QUARTZ_ORE: case Block.NETHER_GOLD_ORE:
                return BS_NETHER_ORE;
            case Block.NETHER_BRICKS: case Block.NETHER_BRICK_STAIRS:
            case Block.NETHER_BRICK_SLAB: case Block.NETHER_BRICK_FENCE: case Block.RED_NETHER_BRICKS:
                return BS_NETHER_BRICKS;
            case Block.BASALT:
                return BS_BASALT;
            case Block.CRIMSON_NYLIUM: case Block.WARPED_NYLIUM:
                return BS_NYLIUM;
            case Block.CRIMSON_STEM: case Block.WARPED_STEM:
            case Block.STRIPPED_CRIMSON_STEM: case Block.STRIPPED_WARPED_STEM:
                return BS_STEM;
            case Block.CRIMSON_PLANKS: case Block.WARPED_PLANKS:
                return BS_NETHER_WOOD;
            case Block.BAMBOO_PLANKS: case Block.BAMBOO_MOSAIC:
            case Block.BAMBOO_BLOCK: case Block.STRIPPED_BAMBOO_BLOCK:
                return BS_BAMBOO_WOOD;
            case Block.BAMBOO_BLK:
                return BS_BAMBOO;
            case Block.NETHER_WART_BLOCK: case Block.WARPED_WART_BLOCK:
                return BS_WART_BLOCK;
            case Block.NETHER_WART_CROP:
                return BS_NETHER_WART_CROP;
            case Block.SHROOMLIGHT:
                return BS_SHROOMLIGHT;
            case Block.CRIMSON_FUNGUS: case Block.WARPED_FUNGUS:
                return BS_FUNGUS;
            case Block.SOUL_SAND:
                return BS_SOUL_SAND;
            case Block.SOUL_SOIL:
                return BS_SOIL_SOIL_CHECK();
            case Block.LANTERN: case Block.SOUL_LANTERN:
                return BS_LANTERN;
            case Block.CHERRY_LOG: case Block.CHERRY_PLANKS: case Block.STRIPPED_CHERRY_LOG:
                return BS_CHERRY_WOOD;
            case Block.CHERRY_LEAVES: case Block.PINK_PETALS:
            case Block.AZALEA_LEAVES: case Block.FLOWERING_AZALEA_LEAVES:
                return id == Block.AZALEA_LEAVES || id == Block.FLOWERING_AZALEA_LEAVES ? BS_AZALEA_LEAVES : BS_CHERRY_LEAVES;
            case Block.MUD:
                return BS_MUD;
            case Block.MOSS_BLOCK:
                return BS_MOSS;
            case Block.SCULK:
                return BS_SCULK;
            case Block.SCULK_CATALYST:
                return BS_SCULK_CATALYST;
            case Block.SCULK_SENSOR:
                return BS_SCULK_SENSOR;
            case Block.SCULK_SHRIEKER:
                return BS_SCULK_SHRIEKER;
            case Block.MANGROVE_ROOTS:
                return BS_MANGROVE_ROOTS;
            case Block.MUDDY_MANGROVE_ROOTS:
                return BS_MUDDY_MANGROVE_ROOTS;
            case Block.AZALEA: case Block.FLOWERING_AZALEA:
                return BS_AZALEA;
            case Block.CAVE_VINES:
                return BS_CAVE_VINES;
            case Block.VINE: case Block.GLOW_LICHEN:
                return BS_VINE;
            case Block.COBWEB:
                return BS_COBWEB;
            case Block.SWEET_BERRY_BUSH:
                return BS_SWEET_BERRY;
            case Block.SUSPICIOUS_SAND:
                return BS_SUSPICIOUS_SAND;
            case Block.SLIME_BLOCK:
                return BS_SLIME;
            case Block.HONEY_BLOCK:
                return BS_HONEY;
            case Block.TARGET:
                return BS_TARGET;
            case Block.LILY_PAD:
                return BS_LILY_PAD;
            case Block.WHEAT_CROP: case Block.CARROT_CROP: case Block.POTATO_CROP: case Block.BEETROOT_CROP:
                return BS_CROP;
            case Block.DIRT: case Block.COARSE_DIRT: case Block.GRAVEL: case Block.CLAY:
            case Block.DIRT_PATH: case Block.FARMLAND: case Block.PODZOL: case Block.MYCELIUM:
                return BS_GRAVEL;
            case Block.SAND: case Block.RED_SAND:
            case Block.WHITE_CONCRETE_POWDER: case Block.RED_CONCRETE_POWDER: case Block.BLUE_CONCRETE_POWDER:
                return BS_SAND;
            case Block.SNOW_BLOCK: case Block.SNOWY_GRASS: case Block.SNOW_LAYER:
                return BS_SNOW;
            case Block.POWDER_SNOW:
                return BS_POWDER_SNOW;
            case Block.WOOL: case Block.CYAN_WOOL: case Block.RED_BED: case Block.CAKE: case Block.CACTUS:
                return BS_WOOL;
            case Block.OAK_LOG: case Block.BIRCH_LOG: case Block.SPRUCE_LOG: case Block.ACACIA_LOG:
            case Block.DARK_OAK_LOG: case Block.JUNGLE_LOG: case Block.MANGROVE_LOG:
            case Block.OAK_PLANKS: case Block.BIRCH_PLANKS: case Block.SPRUCE_PLANKS: case Block.ACACIA_PLANKS:
            case Block.CRAFTING_TABLE: case Block.CHEST: case Block.TRAPPED_CHEST: case Block.BARREL: case Block.BOOKSHELF: case Block.COMPOSTER:
            case Block.LECTERN: case Block.SMITHING_TABLE: case Block.FLETCHING_TABLE: case Block.LOOM: case Block.CARTOGRAPHY_TABLE: case Block.OAK_DOOR:
            case Block.OAK_TRAPDOOR: case Block.OAK_BUTTON: case Block.OAK_FENCE:
            case Block.OAK_PRESSURE_PLATE: case Block.NOTE_BLOCK: case Block.DAYLIGHT_DETECTOR: case Block.OAK_FENCE_GATE:
            case Block.TRIPWIRE_HOOK: case Block.END_ROD: case Block.BEEHIVE:
            case Block.PUMPKIN: case Block.CARVED_PUMPKIN: case Block.JACK_O_LANTERN: case Block.MELON:
            case Block.JUKEBOX: case Block.TORCH: case Block.SOUL_TORCH: case Block.OAK_SIGN:
            case Block.REDSTONE_TORCH: case Block.REDSTONE_TORCH_OFF: case Block.BEE_NEST:
            case Block.RED_MUSHROOM_BLOCK: case Block.BROWN_MUSHROOM_BLOCK: case Block.MUSHROOM_STEM:
            case Block.CHORUS_PLANT: case Block.CHORUS_FLOWER:
            case Block.CAMPFIRE: case Block.SOUL_CAMPFIRE:
                return BS_WOOD;
            case Block.LADDER:
                return BS_LADDER;
            case Block.ANVIL: case Block.CHIPPED_ANVIL: case Block.DAMAGED_ANVIL:
                return BS_ANVIL;
            case Block.SPAWNER:
                return BS_SPAWNER;
            case Block.WATER:
                return BS_WATER;
            case Block.LAVA:
                return BS_LAVA;
            case Block.FIRE: case Block.SOUL_FIRE:
                return BS_FIRE;
            case Block.STONE: case Block.COBBLESTONE: case Block.BEDROCK: case Block.OBSIDIAN: case Block.CRYING_OBSIDIAN:
            case Block.GRANITE: case Block.DIORITE: case Block.ANDESITE: case Block.SANDSTONE:
            case Block.CHISELED_SANDSTONE: case Block.SMOOTH_SANDSTONE:
            case Block.BRICKS: case Block.MOSSY_COBBLE: case Block.STONE_BRICKS: case Block.CHISELED_STONE_BRICKS:
            case Block.QUARTZ_BLOCK: case Block.TERRACOTTA: case Block.ORANGE_TERRACOTTA:
            case Block.YELLOW_TERRACOTTA: case Block.RED_TERRACOTTA: case Block.BLUE_TERRACOTTA:
            case Block.BROWN_TERRACOTTA: case Block.WHITE_TERRACOTTA: case Block.LIGHT_GRAY_TERRACOTTA:
            case Block.WHITE_CONCRETE: case Block.RED_CONCRETE: case Block.BLUE_CONCRETE:
            case Block.DRAGON_EGG: case Block.MOB_HEAD: case Block.ENDER_CHEST: case Block.RESPAWN_ANCHOR:
            case Block.BARRIER: case Block.COMMAND_BLOCK: case Block.SNIFFER_EGG_BLK:
            case Block.COAL_BLOCK: case Block.LAPIS_BLOCK: case Block.REDSTONE_BLOCK:
            case Block.RAW_COPPER_BLOCK: case Block.RAW_IRON_BLOCK: case Block.RAW_GOLD_BLOCK:
            case Block.COAL_ORE: case Block.IRON_ORE: case Block.GOLD_ORE: case Block.LAPIS_ORE:
            case Block.DIAMOND_ORE: case Block.REDSTONE_ORE: case Block.COPPER_ORE: case Block.EMERALD_ORE:
            case Block.FURNACE: case Block.LIT_FURNACE: case Block.BLAST_FURNACE: case Block.LIT_BLAST_FURNACE:
            case Block.SMOKER: case Block.LIT_SMOKER: case Block.GRINDSTONE: case Block.STONECUTTER: case Block.BREWING_STAND:
            case Block.REPEATER: case Block.REPEATER_ON: case Block.COMPARATOR: case Block.COMPARATOR_ON:
            case Block.PISTON: case Block.STICKY_PISTON: case Block.PISTON_HEAD:
            case Block.OBSERVER: case Block.OBSERVER_ON:
            case Block.LEVER: case Block.STONE_BUTTON: case Block.STONE_PRESSURE_PLATE: case Block.REDSTONE_WIRE:
            case Block.END_STONE: case Block.END_STONE_BRICKS: case Block.PURPUR_BLOCK: case Block.PURPUR_PILLAR:
            case Block.BLACKSTONE: case Block.MAGMA_BLOCK: case Block.ENCHANTING_TABLE:
                return BS_STONE;
            case Block.SEAGRASS: case Block.KELP:
                return BS_WET_GRASS;
            case Block.GRASS: case Block.SHORT_GRASS: case Block.TALL_GRASS: case Block.FERN:
            case Block.DANDELION: case Block.POPPY: case Block.CORNFLOWER: case Block.OXEYE_DAISY:
            case Block.DEAD_BUSH: case Block.SUGAR_CANE: case Block.OAK_SAPLING: case Block.HAY_BLOCK:
            case Block.TNT:
            case Block.OAK_LEAVES: case Block.BIRCH_LEAVES: case Block.SPRUCE_LEAVES:
            case Block.DARK_OAK_LEAVES: case Block.JUNGLE_LEAVES: case Block.ACACIA_LEAVES: case Block.MANGROVE_LEAVES:
                return BS_GRASS;
            default:
                return (Block.tool[id] == Block.T_PICK) ? BS_STONE : ((Block.tool[id] == Block.T_AXE) ? BS_WOOD : BS_GRASS);
        }
    }

    private static BlockSound BS_SOIL_SOIL_CHECK() { return BS_SOUL_SOIL; }

    public static void click() { playFile("random/click.ogg", 0.38f, 0.98f, 1.02f, CAT_PLAYER); }
    public static void pop() { playFile("random/pop.ogg", 0.42f, 0.85f, 1.35f, CAT_PLAYER); }
    public static void hurt() { playGroup("damage/hit", 0.78f, 0.86f, 1.04f, CAT_PLAYER); pushSubtitle("Игрок ранен", lisX, lisY, lisZ, false); }
    public static void playerAttack(boolean crit, double x, double y, double z) {
        playGroup3D(crit ? "entity/player/attack/crit" : "entity/player/attack/strong",
                crit ? 0.82f : 0.72f, 0.92f, 1.12f, CAT_PLAYER, x, y, z, 16f);
    }
    public static void burn(double x, double y, double z) {
        playGroup3D("entity/player/hurt/fire_hurt", 0.72f, 0.88f, 1.12f, CAT_PLAYER, x, y, z, 16f);
        pushSubtitle("Игрок горит", x, y, z, false);
    }
    public static void fall(boolean big) { playFile(big ? "damage/fallbig.ogg" : "damage/fallsmall.ogg", 0.65f, 0.95f, 1.05f, CAT_PLAYER); if (big) pushSubtitle("Падение с высоты", lisX, lisY, lisZ, false); }
    public static void anvilLand(double x, double y, double z) { playFile3D("random/anvil_land.ogg", 0.62f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 20f); }
    public static void anvilUse(double x, double y, double z) { playFile3D("random/anvil_use.ogg", 0.68f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 20f); pushSubtitle("Наковальня использована", x, y, z, true); }
    public static void anvilDestroy(double x, double y, double z) { playFile3D("random/anvil_break.ogg", 0.72f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 20f); }
    public static void maceSmash(boolean heavy, boolean onGround, double x, double y, double z) {
        if (!onGround) playGroup3D("item/mace/smash_air", 0.96f, 0.94f, 1.06f, CAT_PLAYER, x, y, z, 28f);
        else if (heavy) playFile3D("item/mace/smash_ground_heavy.ogg", 1.0f, 0.95f, 1.05f, CAT_PLAYER, x, y, z, 36f);
        else playGroup3D("item/mace/smash_ground", 0.96f, 0.92f, 1.08f, CAT_PLAYER, x, y, z, 28f);
        pushSubtitle("Удар булавой", x, y, z, true);
    }
    public static void totemUse(double x, double y, double z) {
        playFile3D("item/totem/use_totem.ogg", 0.92f, 0.98f, 1.02f, CAT_PLAYER, x, y, z, 24f);
        pushSubtitle("Тотем сработал", x, y, z, false);
    }
    public static void campfireCrackle(double x, double y, double z) {
        playGroup3D("block/campfire/crackle", 0.45f, 0.90f, 1.12f, CAT_BLOCK, x, y, z, 14f);
    }
    public static void pistonExtend(double x, double y, double z) {
        playFile3D("tile/piston/out.ogg", 0.55f, 0.90f, 1.10f, CAT_BLOCK, x, y, z, 16f);
        pushSubtitle("Поршень выдвигается", x, y, z, true);
    }
    public static void pistonRetract(double x, double y, double z) {
        playFile3D("tile/piston/in.ogg", 0.55f, 0.90f, 1.10f, CAT_BLOCK, x, y, z, 16f);
        pushSubtitle("Поршень задвигается", x, y, z, true);
    }
    public static void thunder(double x, double y, double z) {
        playGroup3D("ambient/weather/thunder", 1.0f, 0.85f, 1.05f, CAT_WEATHER, x, y, z, 160f);
        pushSubtitle("Удар молнии", x, y, z, false);
    }
    public static void weatherRain(double x, double y, double z) {
        playGroup3D("ambient/weather/rain", 0.24f, 0.94f, 1.06f, CAT_WEATHER, x, y, z, 28f);
    }
    public static void eat() { playGroup("random/eat", 0.55f, 0.90f, 1.12f, CAT_PLAYER); pushSubtitle("Игрок ест", lisX, lisY, lisZ, false); }
    public static void burp() { playFile("random/burp.ogg", 0.56f, 0.90f, 1.05f, CAT_PLAYER); }
    public static void drink() { playFile("random/drink.ogg", 0.55f, 0.92f, 1.08f, CAT_PLAYER); pushSubtitle("Игрок пьёт", lisX, lisY, lisZ, false); }
    public static void drinkHoney() {
        if (!groupFiles("item/bottle/drink_honey").isEmpty()) playGroup("item/bottle/drink_honey", 0.60f, 0.92f, 1.08f, CAT_PLAYER);
        else drink();
    }
    public static void honeySlide(double x, double y, double z) {
        if (!groupFiles("block/honeyblock/slide").isEmpty()) playGroup3D("block/honeyblock/slide", 0.52f, 0.90f, 1.10f, CAT_BLOCK, x, y, z, 16f);
    }
    public static void chorusTeleport(double x, double y, double z) {
        playGroup3D("mob/endermen/portal", 0.78f, 0.94f, 1.06f, CAT_PLAYER, x, y, z, 24f);
        pushSubtitle("Телепортация", x, y, z, true);
    }
    public static void hoeTill(double x, double y, double z) { playGroup3D("item/hoe/till", 0.75f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f); }
    public static void shovelFlatten(double x, double y, double z) { playGroup3D("item/shovel/flatten", 0.75f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f); }
    public static void axeStrip(double x, double y, double z) { playGroup3D("item/axe/strip", 0.75f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f); }
    public static void spyglassUse(double x, double y, double z) { playFile3D("item/spyglass/use.ogg", 0.72f, 0.96f, 1.04f, CAT_PLAYER, x, y, z, 16f); }
    public static void spyglassStop(double x, double y, double z) { playFile3D("item/spyglass/stop.ogg", 0.72f, 0.96f, 1.04f, CAT_PLAYER, x, y, z, 16f); }
    public static void goatHorn(int v, double x, double y, double z) { playFile3D("item/goat_horn/call" + (Math.abs(v) & 7) + ".ogg", 0.95f, 0.96f, 1.04f, CAT_PLAYER, x, y, z, 48f); }
    public static void bonemealUse(double x, double y, double z) { playGroup3D("item/bonemeal/bonemeal", 0.72f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f); }
    public static void dyeUse(double x, double y, double z) { playFile3D("item/dye/dye.ogg", 0.72f, 0.92f, 1.08f, CAT_PLAYER, x, y, z, 16f); }
    public static void fireworkLaunch(double x, double y, double z) { playFile3D("fireworks/launch1.ogg", 0.85f, 0.94f, 1.06f, CAT_PLAYER, x, y, z, 48f); }
    public static void fireworkBlast(double x, double y, double z) { playFile3D("fireworks/blast1.ogg", 0.95f, 0.92f, 1.08f, CAT_PLAYER, x, y, z, 64f); }
    public static void enchantUse(double x, double y, double z) { playGroup3D("block/enchantment_table/enchant", 0.80f, 0.95f, 1.05f, CAT_BLOCK, x, y, z, 16f); }
    public static void smithingUse(double x, double y, double z) { playGroup3D("block/smithing_table/smithing_table", 0.80f, 0.95f, 1.05f, CAT_BLOCK, x, y, z, 16f); }
    public static void freezeHurt(double x, double y, double z) { playGroup3D("entity/player/hurt/freeze_hurt", 0.72f, 0.90f, 1.10f, CAT_PLAYER, x, y, z, 16f); }
    public static void bundleInsert(double x, double y, double z) { playGroup3D("item/bundle/insert", 0.72f, 0.94f, 1.06f, CAT_PLAYER, x, y, z, 16f); }
    public static void bundleRemove(double x, double y, double z) { playGroup3D("item/bundle/remove_one", 0.72f, 0.94f, 1.06f, CAT_PLAYER, x, y, z, 16f); }
    public static void bundleDrop(double x, double y, double z) { playGroup3D("item/bundle/drop_contents", 0.72f, 0.94f, 1.06f, CAT_PLAYER, x, y, z, 16f); }
    public static void splash() { playGroup("liquid/splash", 0.52f, 0.90f, 1.15f, CAT_PLAYER); }
    public static void splash(double x, double y, double z) { playGroup3D("liquid/splash", 0.56f, 0.90f, 1.15f, CAT_PLAYER, x, y, z, 18f); }
    public static void fishingCast(double x, double y, double z) { playFile3D("entity/bobber/castfast.ogg", 0.65f, 0.90f, 1.10f, CAT_PLAYER, x, y, z, 16f); }
    public static void fishingRetrieve(double x, double y, double z) { playGroup3D("entity/bobber/retrieve", 0.65f, 0.90f, 1.10f, CAT_PLAYER, x, y, z, 16f); }
    public static void shulkerBoxOpen(double x, double y, double z) { playFile3D("block/shulker_box/open.ogg", 0.55f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f); }
    public static void shulkerBoxClose(double x, double y, double z) { playFile3D("block/shulker_box/close.ogg", 0.55f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f); }
    public static void swim(double x, double y, double z) { playGroup3D("liquid/swim", 0.14f, 0.68f, 0.82f, CAT_PLAYER, x, y, z, 12f); }
    public static void boatPaddle(double x, double y, double z, boolean water) { playGroup3D(water ? "entity/boat/paddle_water" : "entity/boat/paddle_land", 0.45f, 0.90f, 1.10f, CAT_PLAYER, x, y, z, 14f); }
    public static void fizz(double x, double y, double z) { playFile3D("random/fizz.ogg", 0.62f, 0.85f, 1.25f, CAT_BLOCK, x, y, z, 16f); pushSubtitle("Шипение огня", x, y, z, true); }
    public static void fuse(double x, double y, double z) { playFile3D("random/fuse.ogg", 0.78f, 0.95f, 1.05f, CAT_HOSTILE, x, y, z, 24f); pushSubtitle("Крипер шипит", x, y, z, true); }
    public static void explode(double x, double y, double z) { playGroup3D("random/explode", 0.96f, 0.82f, 1.04f, CAT_BLOCK, x, y, z, 44f); pushSubtitle("Взрыв", x, y, z, true); }
    public static void bowShoot(double x, double y, double z) { bowShoot(x, y, z, 1.0f); }
    public static void bowShoot(double x, double y, double z, float power) {
        float pitch = 1.0f / (rnd.nextFloat() * 0.4f + 1.2f) + Math.max(0f, Math.min(1f, power)) * 0.5f;
        playFile3D("random/bow.ogg", 0.68f, pitch, pitch, CAT_PLAYER, x, y, z, 20f);
        pushSubtitle("Выстрел из лука", x, y, z, true);
    }
    public static void crossbowLoadStart(double x, double y, double z) { playFile3D("item/crossbow/loading_start.ogg", 0.70f, 0.96f, 1.04f, CAT_PLAYER, x, y, z, 16f); }
    public static void crossbowLoadMiddle(double x, double y, double z) { playGroup3D("item/crossbow/loading_middle", 0.70f, 0.95f, 1.05f, CAT_PLAYER, x, y, z, 16f); }
    public static void crossbowLoadEnd(double x, double y, double z) { playFile3D("item/crossbow/loading_end.ogg", 0.75f, 0.96f, 1.04f, CAT_PLAYER, x, y, z, 16f); }
    public static void crossbowShoot(double x, double y, double z) { playGroup3D("item/crossbow/shoot", 0.78f, 0.94f, 1.06f, CAT_PLAYER, x, y, z, 22f); pushSubtitle("Выстрел из арбалета", x, y, z, true); }
    public static void tridentThrow(double x, double y, double z) { playGroup3D("item/trident/throw", 0.85f, 0.94f, 1.06f, CAT_PLAYER, x, y, z, 22f); pushSubtitle("Бросок трезубца", x, y, z, true); }
    public static void tridentHit(double x, double y, double z) { playGroup3D("item/trident/pierce", 0.88f, 0.92f, 1.08f, CAT_PLAYER, x, y, z, 22f); }
    public static void tridentHitGround(double x, double y, double z) { playGroup3D("item/trident/ground_impact", 0.82f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 22f); }
    public static void tridentReturn(double x, double y, double z) { playGroup3D("item/trident/return", 0.80f, 0.94f, 1.06f, CAT_PLAYER, x, y, z, 22f); }
    public static void tridentRiptide(int lvl, double x, double y, double z) { playFile3D("item/trident/riptide" + Math.max(1, Math.min(3, lvl)) + ".ogg", 0.90f, 0.96f, 1.04f, CAT_PLAYER, x, y, z, 24f); }
    public static void tridentThunder(double x, double y, double z) { playGroup3D("item/trident/thunder", 1.0f, 0.95f, 1.05f, CAT_WEATHER, x, y, z, 64f); }
    public static void minecartRoll(double x, double y, double z, boolean riding, boolean underwater) {
        if (underwater) playGroup3D("minecart/inside_underwater", 0.12f, 0.94f, 1.04f, CAT_BLOCK, x, y, z, 14f);
        else playFile3D(riding ? "minecart/inside.ogg" : "minecart/base.ogg", riding ? 0.10f : 0.08f, 0.94f, 1.04f, CAT_BLOCK, x, y, z, 14f);
    }
    public static void ominousBottleDispose(double x, double y, double z) { playFile3D("item/ominous_bottle/dispose.ogg", 0.85f, 0.96f, 1.04f, CAT_PLAYER, x, y, z, 16f); }
    public static void raidOmen(double x, double y, double z) { playFile3D("event/mob_effects/raid_omen.ogg", 0.92f, 0.96f, 1.04f, CAT_HOSTILE, x, y, z, 48f); }
    public static void raidHorn(double x, double y, double z) { playGroup3D("event/raid/raidhorn_0", 1.0f, 0.94f, 1.04f, CAT_HOSTILE, x, y, z, 96f); pushSubtitle("Зов рейда", x, y, z, true); }
    public static void bellResonate(double x, double y, double z) { playFile3D("block/bell/resonate.ogg", 0.95f, 0.98f, 1.02f, CAT_BLOCK, x, y, z, 48f); }
    public static void arrowHit(double x, double y, double z) { playGroup3D("random/bowhit", 0.65f, 0.92f, 1.15f, CAT_BLOCK, x, y, z, 18f); pushSubtitle("Попадание стрелы", x, y, z, true); }
    public static void bucketFillWater(double x, double y, double z) { playGroup3D("item/bucket/fill", 0.68f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f); }
    public static void bucketEmptyWater(double x, double y, double z) { playGroup3D("item/bucket/empty", 0.68f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f); }
    public static void bucketFillLava(double x, double y, double z) { playGroup3D("item/bucket/fill_lava", 0.72f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f); }
    public static void bucketEmptyLava(double x, double y, double z) { playGroup3D("item/bucket/empty_lava", 0.72f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f); }
    public static void chestOpen() { playFile("random/chestopen.ogg", 0.52f, 0.92f, 1.04f, CAT_BLOCK); }
    public static void chestClose() { playFile("random/chestclosed.ogg", 0.52f, 0.92f, 1.04f, CAT_BLOCK); }
    public static void chestOpen3D(double x, double y, double z) { playFile3D("random/chestopen.ogg", 0.56f, 0.92f, 1.04f, CAT_BLOCK, x, y, z, 16f); pushSubtitle("Скрип сундука", x, y, z, true); }
    public static void chestClose3D(double x, double y, double z) { playFile3D("random/chestclosed.ogg", 0.56f, 0.92f, 1.04f, CAT_BLOCK, x, y, z, 16f); pushSubtitle("Сундук закрыт", x, y, z, true); }
    public static void barrelOpen(double x, double y, double z) { playGroup3D("block/barrel/open", 0.62f, 0.92f, 1.06f, CAT_BLOCK, x, y, z, 16f); pushSubtitle("Бочка открыта", x, y, z, true); }
    public static void barrelClose(double x, double y, double z) { playFile3D("block/barrel/close.ogg", 0.62f, 0.92f, 1.06f, CAT_BLOCK, x, y, z, 16f); pushSubtitle("Бочка закрыта", x, y, z, true); }
    public static void composterFill(double x, double y, double z) { playGroup3D("block/composter/fill", 0.65f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f); }
    public static void composterFillSuccess(double x, double y, double z) { playGroup3D("block/composter/fill_success", 0.68f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f); }
    public static void composterReady(double x, double y, double z) { playGroup3D("block/composter/ready", 0.72f, 0.94f, 1.06f, CAT_BLOCK, x, y, z, 16f); pushSubtitle("Компостер готов", x, y, z, true); }
    public static void composterEmpty(double x, double y, double z) { playGroup3D("block/composter/empty", 0.68f, 0.94f, 1.06f, CAT_BLOCK, x, y, z, 16f); }
    public static void brewing(double x, double y, double z) { playGroup3D("block/brewing_stand/brew", 0.70f, 0.94f, 1.06f, CAT_BLOCK, x, y, z, 16f); pushSubtitle("Зельеварение", x, y, z, true); }
    public static void grindstone(double x, double y, double z) { playGroup3D("block/grindstone/grindstone", 0.72f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f); pushSubtitle("Звук точила", x, y, z, true); }
    public static void stonecutter(double x, double y, double z) { playGroup3D("ui/stonecutter/cut", 0.70f, 0.94f, 1.06f, CAT_BLOCK, x, y, z, 16f); pushSubtitle("Резка камня", x, y, z, true); }
    public static void bookPut(double x, double y, double z) { playGroup3D("item/book/close_put", 0.68f, 0.94f, 1.06f, CAT_BLOCK, x, y, z, 16f); }
    public static void bookFlip(double x, double y, double z) { playGroup3D("item/book/open_flip", 0.65f, 0.94f, 1.06f, CAT_BLOCK, x, y, z, 16f); }
    public static void chiseledBookshelfInsert(double x, double y, double z, boolean enchanted) {
        playGroup3D(enchanted ? "block/chiseled_bookshelf/insert_enchanted" : "block/chiseled_bookshelf/insert", 0.72f, 0.95f, 1.05f, CAT_BLOCK, x, y, z, 16f);
    }
    public static void chiseledBookshelfPickup(double x, double y, double z, boolean enchanted) {
        playGroup3D(enchanted ? "block/chiseled_bookshelf/pickup_enchanted" : "block/chiseled_bookshelf/pickup", 0.72f, 0.95f, 1.05f, CAT_BLOCK, x, y, z, 16f);
    }
    public static void levelUp() { playFile("random/levelup.ogg", 0.58f, 0.96f, 1.04f, CAT_PLAYER); }
    public static void xpOrb() { playFile("random/orb.ogg", 0.25f, 0.75f, 1.25f, CAT_PLAYER); }
    public static void ignite() { playFile("fire/ignite.ogg", 0.78f, 0.88f, 1.12f, CAT_BLOCK); }
    public static void ignite(double x, double y, double z) { playFile3D("fire/ignite.ogg", 0.78f, 0.88f, 1.12f, CAT_BLOCK, x, y, z, 16f); }
    public static void portalTrigger() { playFile("portal/trigger.ogg", 0.72f, 0.94f, 1.06f, CAT_AMBIENT); }
    public static void portalTravel() { playFile("portal/travel.ogg", 0.78f, 0.95f, 1.05f, CAT_AMBIENT); pushSubtitle("Шум портала", lisX, lisY, lisZ, false); }
    public static void portalAmbient() { playFile("portal/portal.ogg", 0.34f, 0.85f, 1.15f, CAT_AMBIENT); }

    // Villager, Zombie Villager, Curing, Door & Bell SFX
    public static void villagerIdle(double x, double y, double z) { playGroup3D("mob/villager/idle", 0.65f, 0.90f, 1.12f, CAT_FRIENDLY, x, y, z, 18f); pushSubtitle("Бормотание жителя", x, y, z, true); }
    public static void villagerTrade(double x, double y, double z) { playGroup3D("mob/villager/haggle", 0.72f, 0.92f, 1.08f, CAT_FRIENDLY, x, y, z, 16f); pushSubtitle("Торг с жителем", x, y, z, true); }
    public static void villagerYes(double x, double y, double z) { playGroup3D("mob/villager/yes", 0.75f, 0.92f, 1.08f, CAT_FRIENDLY, x, y, z, 16f); }
    public static void villagerNo(double x, double y, double z) { playGroup3D("mob/villager/no", 0.72f, 0.92f, 1.08f, CAT_FRIENDLY, x, y, z, 16f); }
    public static void zombieInfect(double x, double y, double z) { playFile3D("mob/zombie/infect.ogg", 0.88f, 0.92f, 1.06f, CAT_HOSTILE, x, y, z, 28f); pushSubtitle("Зомби заражает жителя", x, y, z, true); }
    public static void zombieCureStart(double x, double y, double z) { playFile3D("mob/zombie/remedy.ogg", 0.95f, 0.95f, 1.05f, CAT_HOSTILE, x, y, z, 32f); pushSubtitle("Лечение зомби-жителя", x, y, z, true); }
    public static void zombieCureFinish(double x, double y, double z) { playFile3D("mob/zombie/unfect.ogg", 0.92f, 0.95f, 1.05f, CAT_FRIENDLY, x, y, z, 32f); pushSubtitle("Житель вылечен", x, y, z, true); }
    public static void zombieDoorHit(double x, double y, double z) { playGroup3D("mob/zombie/wood", 0.75f, 0.88f, 1.10f, CAT_HOSTILE, x, y, z, 20f); pushSubtitle("Зомби стучит в дверь", x, y, z, true); }
    public static void zombieDoorBreak(double x, double y, double z) { playFile3D("mob/zombie/woodbreak.ogg", 0.85f, 0.92f, 1.08f, CAT_HOSTILE, x, y, z, 24f); pushSubtitle("Дверь выбита", x, y, z, true); }
    public static void doorToggle(boolean open, double x, double y, double z) {
        doorToggle(false, open, x, y, z);
    }
    public static void doorToggle(boolean iron, boolean open, double x, double y, double z) {
        String grp = (iron ? "block/iron_door/" : "block/wooden_door/") + (open ? "open" : "close");
        if (!groupFiles(grp).isEmpty()) playGroup3D(grp, 0.72f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f);
        else playFile3D(open ? "random/door_open.ogg" : "random/door_close.ogg", 0.65f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f);
        pushSubtitle(open ? "Дверь открыта" : "Дверь закрыта", x, y, z, true);
    }
    public static void trapdoorToggle(boolean iron, boolean open, double x, double y, double z) {
        String grp = (iron ? "block/iron_trapdoor/" : "block/wooden_trapdoor/") + (open ? "open" : "close");
        if (!groupFiles(grp).isEmpty()) playGroup3D(grp, 0.72f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f);
        else playFile3D(open ? "random/door_open.ogg" : "random/door_close.ogg", 0.60f, 1.05f, 1.20f, CAT_BLOCK, x, y, z, 16f);
        pushSubtitle(open ? "Люк открыт" : "Люк закрыт", x, y, z, true);
    }
    public static void redstoneClick(double x, double y, double z, float pitch) {
        playFile3D("random/click.ogg", 0.38f, pitch * 0.97f, pitch * 1.03f, CAT_BLOCK, x, y, z, 16f);
    }
    public static void redstoneFizz(double x, double y, double z) {
        playFile3D("random/fizz.ogg", 0.56f, 1.8f, 2.3f, CAT_BLOCK, x, y, z, 16f);
        pushSubtitle("Редстоуновый факел перегорел", x, y, z, true);
    }
    public static void tntFuse(double x, double y, double z) {
        playFile3D("random/fuse.ogg", 0.85f, 0.95f, 1.05f, CAT_BLOCK, x, y, z, 28f);
        pushSubtitle("Шипение динамита", x, y, z, true);
    }
    public static void enderEyeLaunch(double x, double y, double z) {
        playGroup3D("entity/endereye/endereye_launch", 0.75f, 0.92f, 1.08f, CAT_PLAYER, x, y, z, 24f);
        pushSubtitle("Око Эндера запущено", x, y, z, true);
    }
    public static void enderEyeBreak(double x, double y, double z) {
        playGroup3D("entity/endereye/dead", 0.80f, 0.90f, 1.10f, CAT_BLOCK, x, y, z, 24f);
        pushSubtitle("Око Эндера разбилось", x, y, z, true);
    }
    public static void endermanStare(double x, double y, double z) {
        playFile3D("mob/endermen/stare.ogg", 0.88f, 0.95f, 1.05f, CAT_HOSTILE, x, y, z, 36f);
        pushSubtitle("Крик эндермена", x, y, z, true);
    }
    public static void endermanScream(double x, double y, double z) {
        playGroup3D("mob/endermen/scream", 0.82f, 0.92f, 1.08f, CAT_HOSTILE, x, y, z, 36f);
        pushSubtitle("Злость эндермена", x, y, z, true);
    }
    public static void bellRing(double x, double y, double z) { playFile3D("block/bell/bell_use01.ogg", 0.92f, 0.96f, 1.04f, CAT_BLOCK, x, y, z, 40f); pushSubtitle("Звон колокола", x, y, z, true); }
    public static void playNoteBlock(String inst, int pitch, double x, double y, double z) {
        float p = (float) Math.pow(2.0, (Math.max(0, Math.min(24, pitch)) - 12) / 12.0);
        playFile3D("note/" + inst + ".ogg", 0.85f, p, p, CAT_BLOCK, x, y, z, 48f);
    }
    public static void itemFrameSound(String action, double x, double y, double z) {
        playGroup3D("entity/itemframe/" + action, 0.65f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f);
    }
    public static void paintingSound(String action, double x, double y, double z) {
        playGroup3D("entity/painting/" + action, 0.72f, 0.92f, 1.08f, CAT_BLOCK, x, y, z, 16f);
    }
    public static void copperBulbToggle(double x, double y, double z) {
        playFile3D("block/copper_bulb/toggle.ogg", 0.68f, 0.94f, 1.06f, CAT_BLOCK, x, y, z, 16f);
    }
    public static void splashPotion(double x, double y, double z) { playGroup3D("random/glass", 0.75f, 1.05f, 1.25f, CAT_BLOCK, x, y, z, 20f); pushSubtitle("Зелье разбилось", x, y, z, true); }

    public static void dragonWingFlap(double x, double y, double z) {
        playGroup3D("mob/enderdragon/wings", 0.95f, 0.85f, 1.10f, CAT_HOSTILE, x, y, z, 96f);
        pushSubtitle("Взмах крыльев дракона", x, y, z, true);
    }

    public static void mobHurt(int mobType, double x, double y, double z) {
        int cat = mobCat(mobType);
        MobRegistry.Spec s = MobRegistry.get(mobType);
        float pMin = s.pitchMin, pMax = s.pitchMax;
        if (mobType == MobRegistry.PIG || mobType == MobRegistry.SHEEP) { pMin = 1.12f; pMax = 1.32f; }
        else if (mobType == MobRegistry.MOOSHROOM || mobType == MobRegistry.COW) { pMin = 0.92f; pMax = 1.10f; }
        float dist = s.boss ? 48f : (mobType == MobRegistry.GHAST ? 64f : 18f);
        if (s.sndHurt != null) playGroup3D(s.sndHurt, 0.68f, pMin, pMax, cat, x, y, z, dist);
    }

    public static void mobDeath(int mobType, double x, double y, double z) {
        int cat = mobCat(mobType);
        MobRegistry.Spec s = MobRegistry.get(mobType);
        float pMin = s.pitchMin, pMax = s.pitchMax;
        if (mobType == MobRegistry.COW || mobType == MobRegistry.MOOSHROOM
                || mobType == MobRegistry.SHEEP || mobType == MobRegistry.CHICKEN || mobType == MobRegistry.CAT) {
            pMin = 0.72f; pMax = 0.86f;
        }
        float dist = s.boss ? 56f : (mobType == MobRegistry.GHAST ? 72f : 18f);
        if (s.sndDeath != null) playGroup3D(s.sndDeath, 0.76f, pMin, pMax, cat, x, y, z, dist);
    }

    public static void mobAmbient(int mobType, double x, double y, double z) {
        if (mobType == MobRegistry.VILLAGER) { villagerIdle(x, y, z); return; }
        MobRegistry.Spec s = MobRegistry.get(mobType);
        if (s.sndAmb == null) return;
        int cat = mobCat(mobType);
        float dist = s.boss ? 48f : (mobType == MobRegistry.GHAST ? 64f : 18f);
        playGroup3D(s.sndAmb, s.boss ? 0.82f : 0.54f, s.pitchMin, s.pitchMax, cat, x, y, z, dist);
        if (s.ambSubRu != null) pushSubtitle(s.ambSubRu, x, y, z, true);
    }

    public static void step(int blockId) {
        BlockSound s = blockSound(blockId);
        playGroup(s.stepGrp, 0.26f, 0.90f * s.pitch, 1.12f * s.pitch, CAT_BLOCK);
        pushSubtitle("Шаги", lisX, lisY, lisZ, false);
    }

    public static void dig(int blockId) {
        BlockSound s = blockSound(blockId);
        playGroup(s.stepGrp, 0.34f, 0.45f * s.pitch, 0.55f * s.pitch, CAT_BLOCK);
    }

    public static void place(int blockId) {
        BlockSound s = blockSound(blockId);
        playGroup(s.placeGrp, 0.68f, 0.78f * s.pitch, 0.92f * s.pitch, CAT_BLOCK);
        pushSubtitle("Блок установлен", lisX, lisY, lisZ, false);
    }

    public static void place3D(int blockId, double x, double y, double z) {
        BlockSound s = blockSound(blockId);
        playGroup3D(s.placeGrp, 0.68f, 0.78f * s.pitch, 0.92f * s.pitch, CAT_BLOCK, x, y, z, 16f);
        pushSubtitle("Блок установлен", x, y, z, true);
    }

    public static void breakBlock(int blockId) {
        BlockSound s = blockSound(blockId);
        playGroup(s.breakGrp, 0.76f, 0.88f * s.pitch, 1.02f * s.pitch, CAT_BLOCK);
        pushSubtitle("Блок сломан", lisX, lisY, lisZ, false);
    }

    public static void breakBlock3D(int blockId, double x, double y, double z) {
        BlockSound s = blockSound(blockId);
        playGroup3D(s.breakGrp, 0.76f, 0.88f * s.pitch, 1.02f * s.pitch, CAT_BLOCK, x, y, z, 16f);
        pushSubtitle("Блок сломан", x, y, z, true);
    }
}
