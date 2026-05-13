package model;

import java.util.List;


// Esta classe mapeia o objeto JSON raiz que contém a lista 'quizzes'
    public class QuizRoot  {
    private List<Quiz> quizzes;

    // Construtor default (necessário para Gson)
    public QuizRoot() {}

    public List<Quiz> getQuizzes() {
        return quizzes;
    }
}