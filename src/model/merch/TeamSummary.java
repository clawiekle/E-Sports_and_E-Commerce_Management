package model.merch;

import model.Team;

/** A team plus how many products it sells. Used for the team cards (admin and fan). */
public class TeamSummary {
    private final Team team;
    private final int productCount;

    public TeamSummary(Team team, int productCount) {
        this.team = team;
        this.productCount = productCount;
    }

    public Team getTeam() { return team; }
    public int getProductCount() { return productCount; }
}
