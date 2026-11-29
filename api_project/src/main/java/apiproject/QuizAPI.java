package apiproject;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.util.Optional;
import java.util.Scanner;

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
        int topic = typeToTopic(type);
        difficulty = difficulty.toLowerCase().trim(); // trim white space and convert to lowercase for API
        String url = String.format(
                "https://opentdb.com/api.php?amount=10&category=" + topic + "&difficulty=" + difficulty);

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        JSONObject quiz = new JSONObject(response.body());
        return quiz;
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        Scanner scanner = new Scanner(System.in);
        String validPokemon = null;
        String foundType = null;

        while (foundType == null) {
            System.out.println("Enter your favorite Pokémon from generation 1-6:");
            String input = scanner.nextLine();

            Optional<String> typeResult = QuizAPI.fetchType(input);

            if (typeResult.isPresent()) {
                validPokemon = input.trim();
                foundType = typeResult.get();
                System.out.println("Found " + validPokemon + "! Proceeding to quiz structure.");
            } else {
                System.out
                        .println("There is no Pokémon named " + input + "! Please check your spelling and try again.");
            }

        }
        System.out.println("How difficult would you like your quiz to be?");
        System.out.println("(easy, medium, hard)");
        boolean quizReady = false;

        while (quizReady == false) {
            String input = scanner.nextLine();
            String difficulty = "";

            if (!input.equalsIgnoreCase("easy") && !input.equalsIgnoreCase("medium")
                    && !input.equalsIgnoreCase("hard")) {

                System.out.println("Please choose a valid difficulty.");
                quizReady = false;
            } else {

                difficulty = input.toLowerCase();
                System.out.println("You have selected " + difficulty + ".");
                quizReady = true;
            }
        }

        scanner.close();
    }
}
