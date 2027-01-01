package com.example.retrophone.client.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Everything that survives a restart, stored in config/retrophone/phone.json. */
public final class PhoneData {
    public static final class Message {
        public String text;
        public boolean mine;
    }

    public static final class Conversation {
        public String name;
        public int unread;
        public List<Message> messages = new ArrayList<>();
    }

    public static final class Data {
        public boolean darkTheme = false;
        public float volume = 0.8f;
        public float voiceVolume = 1f;
        public String relayUrl = "";
        public String relayPassword = "";
        public Map<String, String> friends = new LinkedHashMap<>();
        public int snakeHigh;
        public int flappyHigh;
        public List<String> notes = new ArrayList<>();
        public Map<String, Conversation> conversations = new LinkedHashMap<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Data data = new Data();

    public static Data get() { return data; }

    public static Path directory() {
        return FabricLoader.getInstance().getConfigDir().resolve("retrophone");
    }

    public static void load() {
        Path file = directory().resolve("phone.json");
        if (!Files.exists(file)) return;
        try {
            Data loaded = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Data.class);
            if (loaded != null) data = loaded;
        } catch (IOException | RuntimeException e) {
            // Keep a copy of a damaged file instead of overwriting it with defaults.
            try {
                Files.copy(file, file.resolveSibling("phone.json.broken"),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
            }
        }
    }

    public static void save() {
        try {
            Files.createDirectories(directory());
            Files.writeString(directory().resolve("phone.json"), GSON.toJson(data), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[retrophone] Could not save data: " + e.getMessage());
        }
    }

    public static void addMessage(UUID peer, String name, String text, boolean mine) {
        Conversation conversation = data.conversations.computeIfAbsent(peer.toString(), k -> new Conversation());
        conversation.name = name;
        Message message = new Message();
        message.text = text;
        message.mine = mine;
        conversation.messages.add(message);
        while (conversation.messages.size() > 50) conversation.messages.removeFirst();
        if (!mine) conversation.unread++;
        save();
    }

    private PhoneData() {}
}
