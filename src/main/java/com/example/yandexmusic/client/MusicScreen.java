package com.example.yandexmusic.client;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.ITextComponent;

public class MusicScreen extends Screen {
    private TextFieldWidget playlistField;
    private String status = "Вставь ссылку на плейлист Яндекс Музыки";
    private String savedUrl = "";

    public MusicScreen() {
        super(new StringTextComponent("Yandex Music"));
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        playlistField = new TextFieldWidget(this.font, center - 145, this.height / 2 - 35,
                290, 20, new StringTextComponent("Ссылка на плейлист"));
        playlistField.setMaxStringLength(2048);
        playlistField.setText(savedUrl);
        this.children.add(playlistField);\n        this.setFocused(playlistField);
        this.addButton(new Button(center - 145, this.height / 2 + 5, 90, 20,
                new StringTextComponent("Сохранить"), button -> savePlaylist()));
        this.addButton(new Button(center - 48, this.height / 2 + 5, 90, 20,
                new StringTextComponent("Открыть ссылку"), button -> openPlaylist()));
        this.addButton(new Button(center + 49, this.height / 2 + 5, 96, 20,
                new StringTextComponent("Закрыть"), button -> this.minecraft.displayGuiScreen(null)));
    }

    private void savePlaylist() {
        String candidate = playlistField.getText().trim();
        if (candidate.startsWith("https://") || candidate.startsWith("http://")) {
            savedUrl = candidate;
            status = "Ссылка сохранена в текущем сеансе.";
        } else {
            status = "Нужна полная ссылка, начинающаяся с http:// или https://";
        }
    }

    private void openPlaylist() {
        savePlaylist();
        if (savedUrl.isEmpty()) return;
        status = "Ссылка готова. Воспроизведение через Яндекс Музыку ещё не подключено.";
        // Deliberately does not launch external processes or access account credentials.
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTicks) {
        this.renderBackground();
        drawCenteredString(this.font, this.title.getString(), this.width / 2, this.height / 2 - 85, 0xFFFFFF);
        drawCenteredString(this.font, "Вставь URL плейлиста и нажми «Сохранить»", this.width / 2,
                this.height / 2 - 60, 0xCFCFCF);
        if (playlistField != null) playlistField.render(mouseX, mouseY, partialTicks);
        drawCenteredString(this.font, status, this.width / 2, this.height / 2 + 38, 0xFFFFFF);
        drawCenteredString(this.font, "M — открыть плеер", this.width / 2, this.height - 28, 0x888888);
        super.render(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (playlistField != null) playlistField.tick();
    }
}
