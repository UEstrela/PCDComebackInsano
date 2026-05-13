package model;

import server.sync.CustomTeamBarrier;
import java.util.ArrayList;
import java.util.List;

public class Team {

    private final String teamId;
    private int accumulatedScore;
    private final List<Player> players;
    private CustomTeamBarrier currentBarrier;

    // Construtor
    public Team(String teamId) {
        this.teamId = teamId;
        this.accumulatedScore = 0;
        this.players = new ArrayList<>();
    }

    // Métodos de Acesso (Getters)
    public String getTeamId() {
        return teamId;
    }

    public int getAccumulatedScore() {
        return accumulatedScore;
    }

    public List<Player> getPlayers() {
        return players;
    }

    // Métodos de Modificação (Utilitários)
    public void addPlayer(Player player) {
        players.add(player);
    }

    public void removePlayer(Player player) {
        players.remove(player);
    }
    
    public void addScore(int points) {
        this.accumulatedScore += points;
    }
    
    public int getNumberOfPlayers() {
        return players.size();
    }

    public CustomTeamBarrier getBarrier() {
        return currentBarrier;
    }

    public void setBarrier(CustomTeamBarrier barrier) {
        this.currentBarrier = barrier;
    }

}
