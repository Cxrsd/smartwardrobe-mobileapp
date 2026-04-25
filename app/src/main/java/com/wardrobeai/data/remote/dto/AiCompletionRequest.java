package com.wardrobeai.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class AiCompletionRequest {

    @SerializedName("model")
    public String model;

    @SerializedName("messages")
    public List<Message> messages;

    @SerializedName("temperature")
    public float temperature;

    @SerializedName("max_tokens")
    public int maxTokens;

    public AiCompletionRequest(String model, String systemPrompt, String userPrompt) {
        this.model = model;
        this.temperature = 0.7f;
        this.maxTokens = 500;
        this.messages = List.of(
                new Message("system", systemPrompt),
                new Message("user", userPrompt)
        );
    }

    public static class Message {
        @SerializedName("role")
        public String role;

        @SerializedName("content")
        public String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
}
