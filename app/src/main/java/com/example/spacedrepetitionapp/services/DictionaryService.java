package com.example.spacedrepetitionapp.services;

import com.example.spacedrepetitionapp.algorithm.SM2Engine;
import com.example.spacedrepetitionapp.models.Flashcard;

import java.util.UUID;

public class DictionaryService {
    public static Flashcard createStandardCard(String word, String meaning, String ipa, String example, String topicId){
        Flashcard card = new Flashcard();
        card.setCardId(UUID.randomUUID().toString());

        card.setFrontWord(word);
        card.setBackMeaning(meaning);
        card.setIpa(ipa);
        card.setExample(example);
        card.setTopicId(topicId);

        card.setEaseFactor(SM2Engine.DEFAULT_EASE_FACTOR);
        card.setRepetition(0);
        card.setInterval(0);
        card.setNextReviewDate(System.currentTimeMillis());
        card.setStatus("New");

        return card;
    }
}
