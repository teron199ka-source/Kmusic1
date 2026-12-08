package com.kmusic.audio;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Читает название, исполнителя и обложку из ID3v2.3/2.4 (mp3). */
public final class Id3 {
    private Id3() {}

    public static void read(File f, Track t) {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(f)))) {
            byte[] h = new byte[10];
            in.readFully(h);
            if (h[0] != 'I' || h[1] != 'D' || h[2] != '3') return;
            int ver = h[3];
            if (ver < 3) return;
            int flags = h[5] & 0xff;
            int size = synch(h, 6);
            if (size <= 0 || size > 20_000_000) return;
            byte[] tag = new byte[size];
            in.readFully(tag);
            int pos = 0;
            if ((flags & 0x40) != 0 && tag.length > 4) {
                pos = ver == 4 ? synch(tag, 0) : be32(tag, 0) + 4;
            }
            while (pos + 10 <= tag.length) {
                if (tag[pos] == 0) break;
                String id = new String(tag, pos, 4, StandardCharsets.ISO_8859_1);
                int fs = ver == 4 ? synch(tag, pos + 4) : be32(tag, pos + 4);
                pos += 10;
                if (fs <= 0 || pos + fs > tag.length) break;
                byte[] data = Arrays.copyOfRange(tag, pos, pos + fs);
                pos += fs;
                if (id.equals("TIT2")) {
                    String s = text(data);
                    if (!s.isEmpty()) t.title = s;
                } else if (id.equals("TPE1")) {
                    String s = text(data);
                    if (!s.isEmpty()) t.artist = s;
                } else if (id.equals("APIC") && t.coverPng == null) {
                    t.coverPng = cover(data);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static int synch(byte[] b, int o) {
        return ((b[o] & 0x7f) << 21) | ((b[o + 1] & 0x7f) << 14) | ((b[o + 2] & 0x7f) << 7) | (b[o + 3] & 0x7f);
    }

    private static int be32(byte[] b, int o) {
        return ((b[o] & 0xff) << 24) | ((b[o + 1] & 0xff) << 16) | ((b[o + 2] & 0xff) << 8) | (b[o + 3] & 0xff);
    }

    private static Charset cs(int enc) {
        switch (enc) {
            case 1: return Charset.forName("UTF-16");
            case 2: return Charset.forName("UTF-16BE");
            case 3: return StandardCharsets.UTF_8;
            default: return StandardCharsets.ISO_8859_1;
        }
    }

    private static String text(byte[] d) {
        if (d.length < 2) return "";
        return new String(d, 1, d.length - 1, cs(d[0])).replace("\0", "").trim();
    }

    private static byte[] cover(byte[] d) {
        try {
            int enc = d[0];
            int i = 1;
            while (i < d.length && d[i] != 0) i++;       // mime
            i += 2;                                      // нулевой байт + тип картинки
            if (enc == 1 || enc == 2) {
                while (i + 1 < d.length && !(d[i] == 0 && d[i + 1] == 0)) i += 2;
                i += 2;
            } else {
                while (i < d.length && d[i] != 0) i++;
                i += 1;
            }
            if (i >= d.length) return null;
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(d, i, d.length - i));
            if (src == null) return null;
            BufferedImage out = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(src, 0, 0, 64, 64, null);
            g.dispose();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            ImageIO.write(out, "png", bo);
            return bo.toByteArray();
        } catch (Throwable e) {
            return null;
        }
    }
}
