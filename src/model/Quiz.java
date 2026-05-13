package model;

import java.util.List;
import java.util.Random;
import java.util.Set;


public class Quiz {
    private String name;
    private List<Question> questions; // Lista de objetos Question
    private transient Random random = new Random();
    private transient java.util.Set<Integer> recentlyUsed = new java.util.HashSet<>();


    public Quiz(String name,List<Question> questions) {
        this.questions = questions;
        this.name = name;
        this.random = new Random();
    }

    // Getters e Setters
    public String getName() {
        return name;
    }

    public List<Question> getQuestions() {
        return questions;
    }

    public Question getRandomQuestion() {
        if (questions == null || questions.isEmpty()) {
            return null;
        }
        if (this.random == null) {
            this.random = new Random();
        }
        if (this.recentlyUsed == null) {
            this.recentlyUsed = new java.util.HashSet<>();
        }

        // If we've used all questions recently, clear the set
        if (recentlyUsed.size() >= questions.size()) {
            recentlyUsed.clear();
        }

        int randomIndex;
        int attempts = 0;
        do {
            randomIndex = random.nextInt(questions.size());
            attempts++;
            // Prevent infinite loop if all questions are used
            if (attempts > questions.size() * 2) {
                recentlyUsed.clear();
                break;
            }
        } while (recentlyUsed.contains(randomIndex));

        recentlyUsed.add(randomIndex);
        return questions.get(randomIndex);
    }

    public int size(){
        return questions.size();
    }

    public void addAll(List<Question> newQuestions) {
        if (newQuestions != null) {
            this.questions.addAll(newQuestions);
        }
    }



}
