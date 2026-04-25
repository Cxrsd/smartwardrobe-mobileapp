package com.wardrobeai.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class AiCompletionResponse {

    @SerializedName("choices")
    public List<Choice> choices;

    public String getContent() {
        if (choices != null && !choices.isEmpty() && choices.get(0).message != null) {
            return choices.get(0).message.content;
        }
        return null;
    }

    public static class Choice {
        @SerializedName("message")
        public Message message;
    }

    public static class Message {
        @SerializedName("role")
        public String role;

        @SerializedName("content")
        public String content;
    }
}
