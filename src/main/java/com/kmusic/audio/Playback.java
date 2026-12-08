package com.kmusic.audio;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

import javax.sound.sampled.*;
import java.io.*;
import java.net.URL;
import java.net.URLConnection;
import java.util.List;

/** Воспроизведение (mp3 и wav) в отдельном потоке. */
public final class Playback {
    private Playback() {}

    public static volatile Track current;
    public static volatile boolean paused;
    public static volatile float volume = 0.7f;
    public static volatile long positionMs;
    public static volatile long durationMs = -1;
    public static volatile long lastChange;    // для панели сверху
    private static volatile int generation;

    public static void pulse() {
        lastChange = System.currentTimeMillis();
    }

    public static void play(Track t) {
        final int gen = ++generation;
        current = t;
        paused = false;
        positionMs = 0;
        durationMs = -1;
        pulse();
        Thread th = new Thread(() -> run(t, gen), "Kmusic-Player");
        th.setDaemon(true);
        th.start();
    }

    public static void stop() {
        generation++;
        current = null;
        paused = false;
    }

    public static void togglePause() {
        if (current == null) {
            List<Track> l = Library.tracks;
            if (!l.isEmpty()) play(l.get(0));
            return;
        }
        paused = !paused;
        pulse();
    }

    public static void next() {
        List<Track> l = Library.tracks;
        if (l.isEmpty()) return;
        int i = current == null ? -1 : l.indexOf(current);
        play(l.get((i + 1) % l.size()));
    }

    public static void prev() {
        List<Track> l = Library.tracks;
        if (l.isEmpty()) return;
        if (current != null && positionMs > 3000) {
            play(current);
            return;
        }
        int i = current == null ? 0 : l.indexOf(current);
        play(l.get((i - 1 + l.size()) % l.size()));
    }

    public static void changeVolume(float d) {
        volume = Math.max(0f, Math.min(1f, volume + d));
    }

    private static void run(Track t, int gen) {
        boolean finished = false;
        try {
            InputStream raw;
            long total = -1;
            if (t.isUrl) {
                URLConnection c = new URL(t.source).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(15000);
                c.setRequestProperty("User-Agent", "Kmusic/1.0");
                total = c.getContentLengthLong();
                raw = c.getInputStream();
            } else {
                File f = new File(t.source);
                total = f.length();
                raw = new FileInputStream(f);
            }
            String low = t.source.toLowerCase();
            if (low.contains("?")) low = low.substring(0, low.indexOf('?'));
            try (InputStream in = raw) {
                if (low.endsWith(".wav")) playWav(in, gen);
                else playMp3(in, total, gen);
            }
            finished = true;
        } catch (Throwable e) {
            Library.status = "Не удалось проиграть: " + e.getMessage();
        }
        if (finished && gen == generation) next();
    }

    private static void applyVolume(SourceDataLine line) {
        try {
            if (!line.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
            Minecraft mc = Minecraft.getInstance();
            float v = volume * mc.options.getSoundSourceVolume(SoundSource.MASTER)
                    * mc.options.getSoundSourceVolume(SoundSource.MUSIC);
            FloatControl c = (FloatControl) line.getControl(FloatControl.Type.MASTER_GAIN);
            float db = v <= 0.0001f ? c.getMinimum() : (float) (20.0 * Math.log10(v));
            c.setValue(Math.max(c.getMinimum(), Math.min(c.getMaximum(), db)));
        } catch (Throwable ignored) {
        }
    }

    private static void waitWhilePaused(SourceDataLine line, int gen) throws InterruptedException {
        if (!paused) return;
        line.stop();
        while (paused && gen == generation) Thread.sleep(50);
        line.start();
    }

    private static void playMp3(InputStream in, long totalBytes, int gen) throws Exception {
        Bitstream bs = new Bitstream(new BufferedInputStream(in, 1 << 16));
        Decoder dec = new Decoder();
        SourceDataLine line = null;
        long samples = 0;
        try {
            Header h;
            while (gen == generation && (h = bs.readFrame()) != null) {
                SampleBuffer sb = (SampleBuffer) dec.decodeFrame(h, bs);
                int ch = dec.getOutputChannels();
                int rate = dec.getOutputFrequency();
                if (line == null) {
                    AudioFormat fmt = new AudioFormat(rate, 16, ch, true, false);
                    line = AudioSystem.getSourceDataLine(fmt);
                    line.open(fmt, 32768);
                    line.start();
                    if (totalBytes > 0 && h.bitrate() > 0) durationMs = totalBytes * 8000L / h.bitrate();
                }
                short[] pcm = sb.getBuffer();
                int len = sb.getBufferLength();
                byte[] b = new byte[len * 2];
                for (int i = 0; i < len; i++) {
                    b[i * 2] = (byte) (pcm[i] & 0xff);
                    b[i * 2 + 1] = (byte) ((pcm[i] >> 8) & 0xff);
                }
                waitWhilePaused(line, gen);
                if (gen != generation) break;
                applyVolume(line);
                line.write(b, 0, b.length);
                samples += len / Math.max(1, ch);
                positionMs = samples * 1000L / rate;
                bs.closeFrame();
            }
            if (line != null && gen == generation) line.drain();
        } finally {
            if (line != null) {
                line.stop();
                line.close();
            }
            try {
                bs.close();
            } catch (Throwable ignored) {
            }
        }
    }

    private static void playWav(InputStream in, int gen) throws Exception {
        AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(in));
        AudioFormat base = ais.getFormat();
        AudioFormat pcmFmt = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, base.getSampleRate(), 16,
                base.getChannels(), base.getChannels() * 2, base.getSampleRate(), false);
        AudioInputStream pcm = AudioSystem.getAudioInputStream(pcmFmt, ais);
        if (ais.getFrameLength() > 0) durationMs = (long) (ais.getFrameLength() * 1000.0 / base.getSampleRate());
        SourceDataLine line = AudioSystem.getSourceDataLine(pcmFmt);
        line.open(pcmFmt, 32768);
        line.start();
        try {
            byte[] buf = new byte[4096];
            long bytes = 0;
            int n;
            while (gen == generation && (n = pcm.read(buf, 0, buf.length)) > 0) {
                waitWhilePaused(line, gen);
                if (gen != generation) break;
                applyVolume(line);
                line.write(buf, 0, n);
                bytes += n;
                positionMs = (long) (bytes * 1000.0 / (pcmFmt.getFrameSize() * pcmFmt.getFrameRate()));
            }
            if (gen == generation) line.drain();
        } finally {
            line.stop();
            line.close();
        }
    }
}
