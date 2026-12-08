package com.kmusic.audio;

import net.minecraftforge.fml.loading.FMLPaths;

import java.io.*;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Плейлист: что добавлено, поиск треков, сохранение. */
public final class Library {
    private Library() {}

    public static final List<Track> tracks = new CopyOnWriteArrayList<>();
    public static volatile String status = "";
    private static final List<String> sources = new ArrayList<>();
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Kmusic-Scan");
        t.setDaemon(true);
        return t;
    });

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("kmusic-sources.txt");
    }

    public static void load() {
        try {
            Path p = file();
            if (!Files.exists(p)) return;
            for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                line = line.trim();
                if (!line.isEmpty()) {
                    sources.add(line);
                    final String s = line;
                    EXEC.submit(() -> scan(s));
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void save() {
        try {
            Files.write(file(), sources, StandardCharsets.UTF_8);
        } catch (Throwable ignored) {
        }
    }

    public static void clear() {
        Playback.stop();
        tracks.clear();
        sources.clear();
        save();
        status = "Плейлист очищен";
    }

    /** Добавить папку, файл, ссылку на mp3/wav или плейлист .m3u. */
    public static void add(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.length() > 1 && s.startsWith("\"") && s.endsWith("\"")) s = s.substring(1, s.length() - 1);
        if (s.isEmpty()) return;
        String low = s.toLowerCase(Locale.ROOT);
        if (low.contains("spotify.com") || low.startsWith("spotify:")) {
            status = "Spotify не отдаёт аудио сторонним программам. Укажите папку или mp3 на ПК.";
            return;
        }
        if (low.contains("music.yandex") || low.contains("yandex.ru/music") || low.contains("yandex.com/music")) {
            status = "Яндекс Музыка не отдаёт аудио сторонним программам. Укажите папку или mp3 на ПК.";
            return;
        }
        if (sources.contains(s)) {
            status = "Это уже добавлено";
            return;
        }
        sources.add(s);
        save();
        status = "Ищу треки...";
        final String src = s;
        EXEC.submit(() -> scan(src));
    }

    private static void scan(String s) {
        int before = tracks.size();
        try {
            String low = s.toLowerCase(Locale.ROOT);
            if (low.startsWith("http://") || low.startsWith("https://")) {
                String path = low.contains("?") ? low.substring(0, low.indexOf('?')) : low;
                if (path.endsWith(".m3u") || path.endsWith(".m3u8")) {
                    for (String line : fetchLines(s)) {
                        line = line.trim();
                        if (line.startsWith("http://") || line.startsWith("https://")) addUrl(line);
                    }
                } else {
                    addUrl(s);
                }
            } else {
                File f = new File(s);
                if (f.isDirectory()) {
                    try (Stream<Path> st = Files.walk(f.toPath(), 4)) {
                        List<File> files = st.map(Path::toFile).filter(Library::isAudio).sorted().collect(Collectors.toList());
                        for (File a : files) addFile(a);
                    }
                } else if (f.isFile() && s.toLowerCase(Locale.ROOT).endsWith(".m3u")) {
                    File base = f.getParentFile();
                    for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
                        line = line.trim();
                        if (line.isEmpty() || line.startsWith("#")) continue;
                        File a = new File(line);
                        if (!a.isAbsolute() && base != null) a = new File(base, line);
                        if (isAudio(a)) addFile(a);
                    }
                } else if (isAudio(f)) {
                    addFile(f);
                }
            }
        } catch (Throwable e) {
            status = "Ошибка: " + e.getMessage();
            return;
        }
        int added = tracks.size() - before;
        status = added > 0 ? "Добавлено треков: " + added : "Ничего не найдено (нужны .mp3 или .wav)";
    }

    private static boolean isAudio(File f) {
        if (f == null || !f.isFile()) return false;
        String n = f.getName().toLowerCase(Locale.ROOT);
        return n.endsWith(".mp3") || n.endsWith(".wav");
    }

    private static List<String> fetchLines(String url) throws IOException {
        URLConnection c = new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(10000);
        c.setRequestProperty("User-Agent", "Kmusic/1.0");
        List<String> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
            String l;
            while ((l = r.readLine()) != null && out.size() < 2000) out.add(l);
        }
        return out;
    }

    private static boolean exists(String src) {
        for (Track t : tracks) if (t.source.equals(src)) return true;
        return false;
    }

    private static void guessNames(Track t, String fileName) {
        String n = fileName;
        int dot = n.lastIndexOf('.');
        if (dot > 0) n = n.substring(0, dot);
        n = n.replace('_', ' ');
        int dash = n.indexOf(" - ");
        if (dash > 0) {
            t.artist = n.substring(0, dash).trim();
            t.title = n.substring(dash + 3).trim();
        } else {
            t.title = n.trim();
        }
    }

    private static void addFile(File f) {
        String src = f.getAbsolutePath();
        if (exists(src)) return;
        Track t = new Track(src, false);
        guessNames(t, f.getName());
        if (f.getName().toLowerCase(Locale.ROOT).endsWith(".mp3")) Id3.read(f, t);
        tracks.add(t);
    }

    private static void addUrl(String url) {
        if (exists(url)) return;
        Track t = new Track(url, true);
        String path = url.contains("?") ? url.substring(0, url.indexOf('?')) : url;
        String name = path.substring(path.lastIndexOf('/') + 1);
        try {
            name = java.net.URLDecoder.decode(name, "UTF-8");
        } catch (Throwable ignored) {
        }
        guessNames(t, name);
        if (t.artist.isEmpty()) t.artist = "Интернет";
        tracks.add(t);
    }

    /** Трек, которым поделился другой игрок (только ссылки). */
    public static void addShared(String from, String title, String artist, String url) {
        if (exists(url)) return;
        Track t = new Track(url, true);
        t.title = title;
        t.artist = artist;
        t.from = from;
        tracks.add(t);
    }
}
