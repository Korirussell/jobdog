package dev.jobdog.backend.resume.review;


import java.util.List;

public interface ReviewModel {

    String answer(List<ModelMessage> messages);
}
