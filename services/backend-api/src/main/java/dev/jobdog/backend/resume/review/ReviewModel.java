package dev.jobdog.backend.resume.review;

import com.theokanning.openai.completion.chat.ChatMessage;

import java.util.List;

public interface ReviewModel {

    String answer(List<ChatMessage> messages);
}
