package shared;

public class JoinMessage extends Message {
    private String username;
    private String teamId;
    private String gameId;

    public JoinMessage(String username, String teamId, String gameId) {
        super("JOIN");
        this.username = username;
        this.teamId = teamId;
        this.gameId = gameId;
    }

    public String getUsername() {
        return username;
    }

    public String getTeamId() {
        return teamId;
    }

    public String getGameId() {
        return gameId;
    }
}
