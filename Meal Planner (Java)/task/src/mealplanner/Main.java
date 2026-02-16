package mealplanner;

import java.io.*;
import java.sql.*;
import java.util.*;

public class Main {
    public static Scanner scanner = new Scanner(System.in);

    public static String DB_URL = "jdbc:postgresql:meals_db";
    public static String USER = "postgres";
    public static String PASS = "1111";

    public enum MealCategory {
        BREAKFAST("Breakfast"),
        LUNCH("Lunch"),
        DINNER("Dinner");

        private final String category;

        MealCategory(String category) {
            this.category = category;
        }

        public String getCategory() {
            return this.category;
        }
    }

    public static void main(String[] args) throws SQLException, IOException {
        initDatabases();

        while (true) {
            System.out.println("What would you like to do (add, show, plan, list plan, save, exit)?");
            switch (scanner.nextLine()) {
                case "add" -> add();
                case "show" -> show();
                case "plan" -> plan();
                case "list plan" -> listPlan();
                case "save" -> save();
                case "exit" -> {
                    System.out.println("Bye!");
                    return;
                }
            }
        }
    }

    public static void initDatabases() throws SQLException {
        initDatabaseMeals();
        initDatabasePlan();
    }

    public static void initDatabaseMeals() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS meals (" +
                     "name VARCHAR(1024) PRIMARY KEY, " +
                     "category VARCHAR(1024), " +
                     "ingridients VARCHAR(1024))";

        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
            Statement stmt = conn.createStatement();
            stmt.executeUpdate(sql);
        }
    }

    public static void initDatabasePlan() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS plan (" +
                     "day VARCHAR(1024), " +
                     "category VARCHAR(1024), " +
                     "meal VARCHAR(1024), " +
                     "PRIMARY KEY (day, category))";

        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
            Statement stmt = conn.createStatement();
            stmt.executeUpdate(sql);
        }
    }

    public static void add() throws SQLException {
        Connection connection = DriverManager.getConnection(DB_URL, USER, PASS);
        connection.setAutoCommit(true);

        System.out.println("Which meal do you want to add (breakfast, lunch, dinner)?");
        String category;
        while (true) {
            category = scanner.nextLine();
            if (category.equals("breakfast") || category.equals("lunch") || category.equals("dinner")) break;
            System.out.println("Wrong meal category! Choose from: breakfast, lunch, dinner.");
        }

        System.out.println("Input the meal's name:");
        String name;
        while (true) {
            name = scanner.nextLine();
            if (name.matches("[a-zA-Z]+")) break;
            System.out.println("Wrong format. Use letters only!");
        }

        System.out.println("Input the ingredients:");
        String ingridients;
        while (true) {
            ingridients = scanner.nextLine().replace("\\s+", "");
            if (ingridients.matches("^[a-zA-Z][,a-zA-Z]]*[a-zA-Z]$")) break;
            System.out.println("Wrong format. Use letters only!");
        }

        String sql = "INSERT INTO meals (name, category, ingridients) VALUES (?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, name);
            pstmt.setString(2, category);
            pstmt.setString(3, ingridients);
            pstmt.executeUpdate();
            System.out.println("The meal has been added!");
        }
    }

    public static void show() throws SQLException {
        System.out.println("Which category do you want to print (breakfast, lunch, dinner)?");
        MealCategory category;
        while (true) {
            String input = scanner.nextLine().trim().toUpperCase();
            try {
                category = MealCategory.valueOf(input);
                break;
            } catch (IllegalArgumentException e) {
                System.out.println("Wrong meal category! Choose from: breakfast, lunch, dinner.");
            }
        }

        String sql = "SELECT * FROM meals WHERE category = ?";

        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, category.getCategory());
            ResultSet rs = pstmt.executeQuery();

            if (!rs.isBeforeFirst()) {
                System.out.println("No meals found.");
            }

            while (rs.next()) {
                System.out.println("\nCategory: " + rs.getString("category"));
                System.out.println("Name: " + rs.getString("name"));
                System.out.println("Ingredients: ");
                Arrays.asList(rs.getString("ingredients").split(",")).forEach(System.out::println);
            }
        }
    }

    public static List<String> showMealsPerCategory(String c, String day) throws SQLException {
        String sql = "SELECT name FROM meals WHERE category = ?";
        List<String> meals = new ArrayList<>();

        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, c);
            ResultSet rs = pstmt.executeQuery();

            if (!rs.isBeforeFirst()) {
                System.out.println("No meals");
            }

            while (rs.next()) {
                meals.add(rs.getString("name"));
            }
            meals.forEach(System.out::println);
            System.out.printf("Choose the lunch for %s from the list above:\n", day);
        }

        return meals;
    }

    public static void plan() throws SQLException {
        String sql = "INSERT INTO plan (day, category, name) VALUES (?, ?, ?)";


        for (String day : List.of("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")) {
            System.out.println(day);
            for (String category : List.of("Breakfast", "Lunch", "Dinner")) {
                List<String> meals = showMealsPerCategory(category, day);
                String meal;
                while (true) {
                    meal = scanner.nextLine();
                    if (meals.contains(meal)) break;
                    System.out.println("This meal doesn’t exist. Choose a meal from the list above.");
                }
                try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
                    PreparedStatement pstmt = conn.prepareStatement(sql);
                    pstmt.setString(1, day);
                    pstmt.setString(2, category);
                    pstmt.setString(3, meal);
                    pstmt.executeUpdate();
                }
            }
            System.out.printf("Yeah! We planned the meals for %s.\n\n", day);
        }

        listPlan();
    }

    public static void listPlan() throws SQLException {
        String sql = "SELECT name FROM plan WHERE day = ? AND category = ?";

        for (String day : List.of("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")) {
            System.out.println("\n" + day);
            for (String category : List.of("Breakfast", "Lunch", "Dinner")) {
                try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
                    PreparedStatement pstmt = conn.prepareStatement(sql);
                    pstmt.setString(1, day);
                    pstmt.setString(2, category);
                    ResultSet rs = pstmt.executeQuery();

                    if (rs.next()) {
                        System.out.printf("%s: %s\n", category, rs.getString("name"));
                    }
                }
            }
        }
    }

    public static Map<String, Integer> getMeals() throws SQLException {
        Map<String, Integer> meals = new HashMap<>();

        String sql = "SELECT name FROM plan";

        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql);

            while (rs.next()) {
                meals.merge(rs.getString("name"), 1, Integer::sum);
            }
        }

        return meals;
    }

    public static Map<String, Integer> getIngredients() throws SQLException, RuntimeException {
        Map<String, Integer> ingredients = new HashMap<>();

        String sql = "SELECT ingredients FROM meals WHERE name = ?";


        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
            PreparedStatement pstmt = conn.prepareStatement(sql);
            for (Map.Entry<String, Integer> entry : getMeals().entrySet()) {
                String name = entry.getKey();
                Integer n = entry.getValue();

                pstmt.setString(1, name);

                ResultSet rs = pstmt.executeQuery();

                if (rs.next()) {
                    for (String ingredient : rs.getString("ingredients").split(",")) {
                        ingredients.merge(ingredient, n, Integer::sum);
                    }
                }
            }
        }

        return ingredients;
    }

    public static void save() throws SQLException, IOException {
        String sql = "SELECT 1 FROM plan LIMIT 1";

        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql);

            if (!rs.next()) {
                System.out.println("Unable to save. Plan your meals first.");
                return;
            }
        }

        System.out.println("Input a filename:");
        File f = new File(scanner.nextLine().trim());

        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f)))) {
            for (Map.Entry<String, Integer> entry : getIngredients().entrySet()) {
                String ingredient = entry.getKey();
                int n = entry.getValue();

                writer.write(ingredient);
                if (n > 0) writer.write(" x" + n);
                writer.newLine();
            }

            System.out.println("Saved!");
        }
    }
}