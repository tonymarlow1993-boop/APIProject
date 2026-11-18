package apiproject;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.io.IOException;

import org.json.JSONObject;
import org.json.JSONException;

public class App 
{
    public static void main( String[] args ) throws IOException, InterruptedException
    {
        String url = String.format("https://opentdb.com/api.php?amount=10");

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            System.out.println("Failed to connect. Status code = " + response.statusCode());
        } else {
            System.out.println("Connection successful!");
        }
    }
}
