package model;
import com.google.gson.Gson;
import com.google.gson.stream.JsonReader;
import model.Question; // Sua classe de modelo
import model.Quiz;  // Sua classe raiz que contém List<Quiz>
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GameState {

    private final Gson gson = new Gson();
    private Quiz availableQuestions = new Quiz(null,new ArrayList<>()); // Membro da classe GameEngine
    private String gameCode;
    final int maxTeams = 2;
    final int playersPerTeam = 10;




    public void loadAllQuestions(String path) {
        try (
                FileReader fileReader = new FileReader(path);
                JsonReader reader = new JsonReader(fileReader)
        ) {
            Quiz loadedRoot = gson.fromJson(reader, Quiz.class);
            this.availableQuestions = loadedRoot;
        } catch (IOException e) {
            System.err.println("Erro ao ler o ficheiro JSON '" + path + "': " + e.getMessage());
        }
    }


    public Quiz getAvailableQuestions() {
        return availableQuestions;
    }



}
