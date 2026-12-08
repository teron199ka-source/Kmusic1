package com.kmusic.audio;

public class Track {
    public final String source;   // путь к файлу или ссылка
    public final boolean isUrl;
    public volatile String title = "";
    public volatile String artist = "";
    public volatile byte[] coverPng;      // PNG 64x64
    public volatile String from = "";     // от кого пришёл трек

    public Track(String source, boolean isUrl) {
        this.source = source;
        this.isUrl = isUrl;
    }

    public String displayTitle() {
        return title == null || title.isEmpty() ? "Без названия" : title;
    }

    public String displayArtist() {
        return artist == null || artist.isEmpty() ? "Неизвестный исполнитель" : artist;
    }
}
