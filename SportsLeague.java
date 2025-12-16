import java.io.*;
import java.util.*;


public class SportsLeague {

    private static Map<String, Team> teamMap = new HashMap<>();
    private static List<Match> matches = new ArrayList<>();
    private static Map<Team, Stats> standings = new HashMap<>();
    private static Simulator simulator = new RandomSimulator();

    // INPUT CSV FILES (change if required)
    private static final String TEAMS_FILE ="C://Users//tejas//OneDrive//Desktop//Java//Teams.csv";
    private static final String FIXTURES_FILE ="C://Users//tejas//OneDrive//Desktop//Java//fixtures.csv";

    // OUTPUT FILES (created automatically)
    private static final String RESULTS_FILE = "results.txt";
    private static final String STANDINGS_FILE = "standings.csv";

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);
        System.out.println("Sports League Table Simulator");

        while (true) {
            System.out.println("\nCommands: LoadTeams | Simulate | Standings | Exit");
            System.out.print("> ");
            String cmd = sc.nextLine().trim().toLowerCase();

            switch (cmd) {
                case "loadteams":
                    loadTeamsAndFixtures();
                    break;
                case "simulate":
                    simulateMatches();
                    break;
                case "standings":
                    showStandings();
                    break;
                case "exit":
                    System.out.println("Program exited.");
                    sc.close();
                    return;
                default:
                    System.out.println("Invalid command!");
            }
        }
    }

    private static void loadTeamsAndFixtures() {
        try {
            List<Team> teams = FileUtils.loadTeams(TEAMS_FILE);

            teamMap.clear();
            matches.clear();
            standings.clear();

            for (Team t : teams) {
                teamMap.put(t.getName().toLowerCase(), t);
                standings.put(t, new Stats());
            }

            List<String> fixtureLines = FileUtils.loadFixtures(FIXTURES_FILE);
            for (String line : fixtureLines) {
                try {
                    matches.add(MatchFactory.createMatch(line, teamMap));
                } catch (InvalidFixtureException e) {
                    System.out.println("Skipped fixture: " + e.getMessage());
                }
            }

            System.out.println("Teams loaded: " + teams.size());
            System.out.println("Fixtures loaded: " + matches.size());

        } catch (IOException e) {
            System.out.println("File error: " + e.getMessage());
        }
    }

    private static void simulateMatches() {
        if (matches.isEmpty()) {
            System.out.println("Load teams first!");
            return;
        }

        standings.replaceAll((k, v) -> new Stats());  

        for (Match m : matches) {
            simulator.simulate(m);

            standings.get(m.getHomeTeam())
                    .update(m.getHomeScore(), m.getAwayScore());
            standings.get(m.getAwayTeam())
                    .update(m.getAwayScore(), m.getHomeScore());
        }

        try {
            FileUtils.saveResults(matches, RESULTS_FILE);
            FileUtils.saveStandings(sortStandings(), STANDINGS_FILE);
            System.out.println("Simulation complete.");
        } catch (IOException e) {
            System.out.println("Write error: " + e.getMessage());
        }
    }

    private static void showStandings() {
        System.out.println("Team MP W D L GF GA GD Pts");
        sortStandings().forEach((t, s) -> {
            System.out.println(
                t.getName() + " " +
                s.getPlayed() + " " +
                s.getWins() + " " +
                s.getDraws() + " " +
                s.getLosses() + " " +
                s.getGoalsFor() + " " +
                s.getGoalsAgainst() + " " +
                s.getGoalDifference() + " " +
                s.getPoints()
            );
        });
    }

    private static Map<Team, Stats> sortStandings() {
        List<Map.Entry<Team, Stats>> list =
                new ArrayList<>(standings.entrySet());

        list.sort((a, b) -> {
            Stats s1 = a.getValue();
            Stats s2 = b.getValue();
            if (s2.getPoints() != s1.getPoints())
                return s2.getPoints() - s1.getPoints();
            if (s2.getGoalDifference() != s1.getGoalDifference())
                return s2.getGoalDifference() - s1.getGoalDifference();
            return s2.getGoalsFor() - s1.getGoalsFor();
        });

        LinkedHashMap<Team, Stats> sorted = new LinkedHashMap<>();
        for (var e : list) sorted.put(e.getKey(), e.getValue());
        return sorted;
    }
}


class Team {
    private String name;
    public Team(String name) { 
        this.name = name; 
    }
    public String getName() {
         return name; 
        }
}


class Stats {
    private int played, wins, draws, losses, gf, ga, points;

    public void update(int scored, int conceded) {
        played++;
        gf += scored;
        ga += conceded;
        if (scored > conceded) { 
            wins++; points += 3; 
        }
        else if (scored == conceded) {
             draws++; points += 1;
             }
        else {
             losses++;
             }
    }

    public int getPlayed() {
         return played; 
        }
    public int getWins() { 
        return wins; 
    }
    public int getDraws() {
         return draws;
         }
    public int getLosses() {
         return losses; 
        }
    public int getGoalsFor() {
         return gf;
         }
    public int getGoalsAgainst() {
         return ga;
         }
    public int getGoalDifference() {
         return gf - ga;
         }
    public int getPoints() {
         return points;
         }
}


class Match {
    private Team home, away;
    private int homeScore, awayScore;

    public Match(Team h, Team a) {
        home = h; away = a;
    }
    public Team getHomeTeam() { return home; }
    public Team getAwayTeam() { return away; }
    public int getHomeScore() { return homeScore; }
    public int getAwayScore() { return awayScore; }
    public void setScore(int h, int a) {
        homeScore = h; awayScore = a;
    }
}


interface Simulator {
    void simulate(Match m);
}

class RandomSimulator implements Simulator {
    public void simulate(Match m) {
        int h = (int)(Math.random() * 5);
        int a = (int)(Math.random() * 5);
        m.setScore(h, a);
    }
}


class MatchFactory {
    public static Match createMatch(String line, Map<String, Team> map)
            throws InvalidFixtureException {

        String[] t = line.split(",");
        if (t.length != 2)
            throw new InvalidFixtureException("Invalid fixture: " + line);

        Team h = map.get(t[0].trim().toLowerCase());
        Team a = map.get(t[1].trim().toLowerCase());

        if (h == null || a == null)
            throw new InvalidFixtureException("Unknown team in: " + line);

        return new Match(h, a);
    }
}


class FileUtils {

    public static List<Team> loadTeams(String file) throws IOException {
        List<Team> list = new ArrayList<>();
        BufferedReader br = new BufferedReader(new FileReader(file));
        String line;
        while ((line = br.readLine()) != null)
            list.add(new Team(line.trim()));
        br.close();
        return list;
    }

    public static List<String> loadFixtures(String file) throws IOException {
        List<String> list = new ArrayList<>();
        BufferedReader br = new BufferedReader(new FileReader(file));
        String line;
        while ((line = br.readLine()) != null)
            list.add(line);
        br.close();
        return list;
    }

    public static void saveResults(List<Match> matches, String file)
            throws IOException {
        BufferedWriter bw = new BufferedWriter(new FileWriter(file));
        for (Match m : matches) {
            bw.write(
                m.getHomeTeam().getName() + " " +
                m.getHomeScore() + "-" +
                m.getAwayScore() + " " +
                m.getAwayTeam().getName()
            );
            bw.newLine();
        }
        bw.close();
    }

    public static void saveStandings(Map<Team, Stats> map, String file)
            throws IOException {
        BufferedWriter bw = new BufferedWriter(new FileWriter(file));
        bw.write("Team,MP,W,D,L,GF,GA,GD,Points\n");
        for (var e : map.entrySet()) {
            Stats s = e.getValue();
            bw.write(
                e.getKey().getName() + "," +
                s.getPlayed() + "," +
                s.getWins() + "," +
                s.getDraws() + "," +
                s.getLosses() + "," +
                s.getGoalsFor() + "," +
                s.getGoalsAgainst() + "," +
                s.getGoalDifference() + "," +
                s.getPoints()
            );
            bw.newLine();
        }
        bw.close();
    }
}


class InvalidFixtureException extends Exception {
    public InvalidFixtureException(String msg) {
        super(msg);
    }
}
