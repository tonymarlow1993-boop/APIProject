package apiproject;

import java.net.URI;
import java.net.URLEncoder;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.nio.charset.StandardCharsets;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintStream;

import java.util.Optional;
import java.util.Scanner;
import java.util.ArrayList;
import java.util.Collections;

import org.json.JSONObject;
import org.json.JSONArray;
import org.json.JSONException;

public class QuizAPI {

    public static Optional<String> fetchType(String pokemon) throws IOException, InterruptedException, JSONException {
        pokemon = pokemon.trim().toLowerCase(); // trim white space, and convert to lowercase for pokeAPI
        pokemon = pokemon.replaceAll("[.']", "").replaceAll("[\\s:]+", "-"); // format names for pokeAPI
        String encodedPokemon = URLEncoder.encode(pokemon, StandardCharsets.UTF_8); // encode as a safety measure
        String url = String.format("https://pokeapi.co/api/v2/pokemon/" + encodedPokemon); // create URL

        HttpClient client2 = HttpClient.newHttpClient(); // send URL request and retrieve response
        HttpRequest request2 = HttpRequest.newBuilder().uri(URI.create(url)).build();
        HttpResponse<String> response2 = client2.send(request2, HttpResponse.BodyHandlers.ofString());

        if (response2.statusCode() != 200) { // check to see if the request returns positive

            return Optional.empty(); // return optional as a safety to return to main while loop in Main
        }

        JSONObject poke = new JSONObject(response2.body()); // parse through API response to get the required
                                                            // information
        JSONArray firstSlot = poke.getJSONArray("types");
        JSONObject typeApi = firstSlot.getJSONObject(0);
        JSONObject typeList = typeApi.getJSONObject("type");
        String type = typeList.getString("name");

        return Optional.of(type); // return the type of the pokemon for topic conversion
    }

    public static int typeToTopic(String type) throws IOException, InterruptedException, JSONException {

        return switch (type) { // convert pokemon type to an integer for OpenTDB
            case "fire", "poison" -> 17; // Science & Nature
            case "water", "ground" -> 22; // Geography
            case "grass", "bug" -> 27; // Animals
            case "electric" -> 18; // Science: Computers
            case "ice", "fighting" -> 21; // Sports
            case "rock" -> 23; // History
            case "flying" -> 28; // Vehicles
            case "psychic" -> 19; // Science: Mathematics
            case "ghost" -> 20; // Mythology
            case "dragon" -> 10; // Entertainment: Books
            case "dark" -> 11; // Entertainment: Film
            case "steel" -> 30; // Science: Gadgets
            case "fairy" -> 12; // Entertainment: Music
            case "normal" -> 9; // General Knowledge
            default -> 9; // General Knowledge
        };
    }

    public static JSONObject getQuiz(String type, String difficulty)
            throws IOException, InterruptedException {
        int topic = typeToTopic(type); // call typeToTopic to define topic for OpenTDB API
        difficulty = difficulty.toLowerCase().trim(); // trim white space and convert to lowercase for API
        String url = String.format(
                "https://opentdb.com/api.php?amount=10&category=" + topic + "&difficulty=" + difficulty
                        + "&encode=url3986"); // create URL with encoded parameters

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) { // response check to ensure the API call was successful
            System.out.println("Error: Status code " + response.statusCode());
        }
        JSONObject quiz = new JSONObject(response.body()); // construct JSON object
        return quiz;
    }

    public static int presentQuiz(JSONObject quiz, int value, Scanner scanner) {
        int score = 0;
        JSONArray results = quiz.getJSONArray("results");
        for (int i = 0; i < results.length(); i++) { // set conditional to iterate through the number of questions
            ArrayList<String> answers = new ArrayList<>(); // create an array list to store answers

            JSONObject question = results.getJSONObject(i); // extract the question and answers from quiz
            String questionText = decode(question.getString("question")); // decode the question to resolve odd
                                                                          // characters
            String correctAnswer = decode(question.getString("correct_answer")); // decode the correct answer to resolve
                                                                                 // odd characters
            answers.add(correctAnswer); // add the correct answer to the array list of answers
            JSONArray incorrectAnswers = question.getJSONArray("incorrect_answers"); // extract the incorrect answers
            for (int j = 0; j < incorrectAnswers.length(); j++) {
                answers.add(decode(incorrectAnswers.getString(j))); // decode the incorect answers one at a time and add
                                                                    // them to the array list
            }

            System.out.println("Question " + (i + 1) + ": " + questionText); // number and print the question
            System.out.println();
            score += processAnswer(answers, correctAnswer, value, scanner); // call process Answer to handle user input
                                                                            // and scoring

            System.out.println(""); // add a line break between questions
        }
        return score;
    }

    public static String decode(String encoded) { // method for decoding the URL encoded strings from the API
        return URLDecoder.decode(encoded, StandardCharsets.UTF_8);
    }

    public static int processAnswer(ArrayList<String> answers, String correctAnswer, int value, Scanner scanner) {
        Collections.shuffle(answers); // shuffle the answers to randomize their order

        while (answers.size() > 1) {
            for (int i = 0; i < answers.size(); i++) {
                System.out.println((i + 1) + ": " + answers.get(i)); // print out answers with numbers for user input
            }
            System.out.println();
            System.out.println("Please enter the number of your answer:"); // prompt user for input

            int userResponse = Integer.parseInt(scanner.nextLine()); // parse user input as an integer
            System.out.println();
            if (userResponse < 1 || userResponse > answers.size()) { // conditional to check if user input is valid
                System.out.println("Invalid input. Please enter a number between 1 and " + answers.size() + ".");
                continue;
            }
            if (answers.get(userResponse - 1).equals(correctAnswer)) { // check if the user input matches the correct
                                                                       // answer
                System.out.println("Correct! You earned " + value + " points.");
                return value;

            } else { // if the user input is incorrect, remove the answer from the list and reduce
                     // point value.
                System.out.println("Incorrect! Please try again.");
                answers.remove(userResponse - 1);
                value = value / 2;
                continue;
            }

        }
        System.out.println("Incorrect! The correct answer was: " + correctAnswer); // inform the user of the correct
                                                                                   // answer once attempts are exhausted
        return 0;
    }

    public static void saveScore(String name, int score, int attempts) {
        File file = new File("scores.txt"); // create a file object for scores.txt
        ArrayList<String> lines = new ArrayList<>();
        boolean userFound = false;

        if (file.exists()) { // conditional to check if file exists first
            try {
                Scanner fileScanner = new Scanner(file); // create a scanner for the file
                while (fileScanner.hasNextLine()) { // iterate through each line in the file
                    String line = fileScanner.nextLine();
                    String[] parts = line.split(":", 2); // segment the lines into name and score/attempts

                    if (parts.length == 2 && parts[0].trim().equalsIgnoreCase(name)) { // check if the line matches the
                                                                                       // player's name
                        String[] scoreParts = parts[1].trim().split(" "); // split the score and attempts into separate
                                                                          // parts
                        int oldScore = Integer.parseInt(scoreParts[0]); // parse the old score
                        int oldAttempts = Integer.parseInt(scoreParts[2]); // parse the old attempts

                        int updatedScore = oldScore + score; // combine the old and new scores and attempts
                        int updatedAttempts = oldAttempts + attempts;

                        lines.add(name + ": " + updatedScore + " points, " + updatedAttempts + " attempts"); // add the
                                                                                                             // updated
                                                                                                             // line to
                                                                                                             // the list
                        userFound = true;
                    } else {
                        lines.add(line); // maintain the existing lines if they don't match
                    }
                }
                fileScanner.close();
            } catch (FileNotFoundException e) { // catch file not found exception and print an error message
                System.err.println("Error reading existing scores.");
            }
        }

        if (!userFound) { // conditional for if the user in not found in the file
            lines.add(name + ": " + score + " points, " + attempts + " attempts"); // generate a new line for the user
        }

        try {
            PrintStream out = new PrintStream(file); // create a print stream to rewrite the file with the updated
                                                     // scores
            for (String line : lines) {
                out.println(line);
            }
            out.close();
        } catch (FileNotFoundException e) { // catch and print error message if the file cannot be written to
            System.err.println("Error saving score.");
        }
    }

    public static int loadScore(String name) {
        try {
            Scanner scanner = new Scanner(new java.io.File("scores.txt")); // create a scanner to read scores.txt
            int totalScore = 0;
            int totalAttempts = 0;

            while (scanner.hasNextLine()) { // iterate through each line in the file
                String line = scanner.nextLine();
                String[] parts = line.split(":", 2); // split the line into name and score/attempts

                if (parts.length == 2 && parts[0].trim().equalsIgnoreCase(name)) { // check if the line matches the
                                                                                   // player's name
                    String[] scoreParts = parts[1].trim().split(" "); // split the score and attempts into separate
                                                                      // parts

                    if (scoreParts.length >= 4) {
                        int score = Integer.parseInt(scoreParts[0]); // index 0 for score
                        int attempts = Integer.parseInt(scoreParts[2]); // index 2 for attempts
                        totalScore += score; // accumulate the total score and attempts for the player
                        totalAttempts += attempts;
                    }
                }
            }
            scanner.close();
            System.out.println("Loaded previous scores for " + name + ": " + totalScore + " points, " + totalAttempts
                    + " attempts"); // inform the user of their previous scores and attempts
            return totalScore;

        } catch (FileNotFoundException e) { // catch and print error message if the file cannot be found
            System.err.println("No previous scores found.");
            return 0;
        }
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        Scanner scanner = new Scanner(System.in);
        String validPokemon = null;
        String foundType = null;
        String difficulty = "";
        int value = 0;
        int attempts = 0;

        System.out.println("Would you like to load a previous score? (yes/no)");
        String input = scanner.nextLine().trim();
        if (input.equalsIgnoreCase("yes")) {
            System.out.println("Enter your name:");
            String name = scanner.nextLine().trim();
            loadScore(name);
        } else {
            System.out.println("Starting a new game.");
        }
        while (foundType == null) {
            System.out.println("Enter your favorite Pokémon from generation 1-6:");
            input = scanner.nextLine().trim();

            Optional<String> typeResult = QuizAPI.fetchType(input);

            if (typeResult.isPresent()) {
                validPokemon = input.trim();
                foundType = typeResult.get();
                System.out.println("Found " + validPokemon + "! Proceeding to quiz structure.");
            } else {
                System.out.println("There is no Pokémon named " + input +
                        "! Please check your spelling and try again.");
            }

        }
        System.out.println("How difficult would you like your quiz to be?");
        System.out.println("(easy, medium, hard)");
        boolean quizReady = false;

        while (quizReady == false) {
            input = scanner.nextLine().trim();

            if (!input.equalsIgnoreCase("easy") && !input.equalsIgnoreCase("medium")
                    && !input.equalsIgnoreCase("hard")) {

                System.out.println("Please choose a valid difficulty.");
                quizReady = false;
            } else {

                difficulty = input.toLowerCase();
                System.out.println("You have selected " + difficulty + ".");

                if (difficulty.equals("easy")) {
                    value = 20;
                    System.out.println("You will receive " + value + " points for each correct answer.");
                    System.out.println();
                } else if (difficulty.equals("medium")) {
                    value = 40;
                    System.out.println("You will receive " + value + " points for each correct answer.");
                    System.out.println();
                } else if (difficulty.equals("hard")) {
                    value = 60;
                    System.out.println("You will receive " + value + " points for each correct answer.");
                    System.out.println();
                }
                quizReady = true;
            }
        }

        JSONObject quiz = getQuiz(foundType, difficulty);
        int score = presentQuiz(quiz, value, scanner);
        attempts++;

        System.out.println("Congratulations on completing your quiz! You earned a total of " + score + " points.");
        System.out.println("Would you like to save your score? (yes/no)");
        String saveResponse = scanner.nextLine().trim();
        if (saveResponse.equalsIgnoreCase("yes")) {
            System.out.println("Please enter your name:");
            String name = scanner.nextLine().trim();
            saveScore(name, score, attempts);
        }

        scanner.close();
    }
}
