import com.sun.speech.freetts.Voice;
import com.sun.speech.freetts.VoiceManager;

import java.time.LocalTime;
import java.util.Scanner;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import org.json.JSONObject;
import java.awt.Desktop;
import java.net.URI;
import java.io.File;
import java.io.IOException;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Main {
    private static Voice voice;
    private static final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    static {
        System.setProperty("freetts.voices", "com.sun.speech.freetts.en.us.cmu_us_kal.KevinVoiceDirectory");
        voice = VoiceManager.getInstance().getVoice("kevin16");
        if (voice != null) {
            voice.allocate();
        } else {
            System.err.println("Error: Text-to-Speech voice not found.");
        }
    }

    public static void speak(String audio) {
        if (voice != null) {
            voice.speak(audio);
        } else {
            System.err.println("Text-to-Speech voice not initialized.");
        }
    }

    public static void showHelp() {
        String help = String.join("\n",
                "Here are some things you can say:",
                "- play music",
                "- open vscode",
                "- open file manager",
                "- open gallery",
                "- open notepad",
                "- open calculator",
                "- tell me a joke",
                "- open youtube",
                "- open google",
                "- wikipedia <topic>",
                "- time",
                "- weather in <city>",
                "- set reminder in <N> minutes: <message>",
                "- exit");
        System.out.println(help);
        speak("I have printed a list of commands you can try.");
    }

    public static void setReminderAfterMinutes(int minutes, String message) {
        if (minutes <= 0) {
            speak("Please specify a positive number of minutes.");
            return;
        }
        speak("Setting a reminder in " + minutes + " minutes.");
        scheduler.schedule(() -> {
            String reminder = "Reminder: " + (message == null || message.isBlank() ? "Time is up" : message);
            System.out.println(reminder);
            speak(reminder);
        }, minutes, TimeUnit.MINUTES);
    }

    public static String getWeather(String location) {
        if (location == null || location.isBlank()) {
            return "Please provide a city or location.";
        }
        try {
            String encoded = java.net.URLEncoder.encode(location, "UTF-8");
            URL url = new URL("https://wttr.in/" + encoded + "?format=j1");
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);

            try (BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) {
                    sb.append(line);
                }
                JSONObject json = new JSONObject(sb.toString());
                JSONObject current = json.getJSONArray("current_condition").getJSONObject(0);
                String tempC = current.optString("temp_C", "?");
                String feelsLike = current.optString("FeelsLikeC", tempC);
                String desc = current.getJSONArray("weatherDesc").getJSONObject(0).optString("value", "");
                return "Weather in " + location + ": " + desc + ", " + tempC + "°C (feels like " + feelsLike + "°C).";
            }
        } catch (Exception e) {
            System.err.println("Error fetching weather: " + e.getMessage());
            return "I couldn't fetch the weather right now.";
        }
    }

    public static void wishMe() {
        LocalTime now = LocalTime.now();
        int hour = now.getHour();

        if (hour >= 0 && hour < 12) {
            speak("Good Morning!");
        } else if (hour >= 12 && hour < 18) {
            speak("Good Afternoon!");
        } else {
            speak("Good Evening!");
        }
        speak("I am Siri. Please tell me how may I help you");
    }

    public static String takeCommand() {
        speak("I'm listening...");
        System.out.println("Listening...");
        String query = "None"; // Placeholder for speech recognition

        // TODO: Integrate a Java speech recognition library (e.g., CMU Sphinx-4)
        // For now, we'll simulate input or use a simple console input
        System.out.print("User input (simulated speech): ");
        Scanner scanner = new Scanner(System.in);
        query = scanner.nextLine();
        // scanner.close(); // Don't close here, as it will close System.in

        System.out.println("User said: " + query + "\n");
        return query;
    }

    public static String searchWikipedia(String query) {
        String wikipediaSummary = "I could not find any information on that.";
        speak("Searching Wikipedia...");
        try {
            String encodedQuery = java.net.URLEncoder.encode(query, "UTF-8");
            URL url = new URL("https://en.wikipedia.org/w/api.php?action=query&format=json&prop=extracts&exintro=&explaintext=&redirects=1&titles=" + encodedQuery);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");

            BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            String inputLine;
            StringBuilder content = new StringBuilder();
            while ((inputLine = in.readLine()) != null) {
                content.append(inputLine);
            }
            in.close();

            JSONObject jsonResponse = new JSONObject(content.toString());
            JSONObject pages = jsonResponse.getJSONObject("query").getJSONObject("pages");
            String pageId = pages.keys().next(); // Get the first (and likely only) page ID
            if (pageId != null && !pageId.equals("-1")) {
                wikipediaSummary = pages.getJSONObject(pageId).getString("extract");
                // Truncate to 2 sentences, similar to Python's wikipedia.summary(sentences=2)
                String[] sentences = wikipediaSummary.split("(?<=[.!?])\\s*");
                if (sentences.length > 2) {
                    wikipediaSummary = sentences[0] + ". " + sentences[1] + ".";
                } else if (sentences.length == 2) {
                    wikipediaSummary = sentences[0] + ". " + sentences[1] + ".";
                } else if (sentences.length == 1 && !sentences[0].isEmpty()) {
                    wikipediaSummary = sentences[0] + ".";
                }
            }
        } catch (Exception e) {
            System.err.println("Error fetching Wikipedia results: " + e.getMessage());
            wikipediaSummary = "I could not find any information on that.";
        }
        return wikipediaSummary;
    }

    public static void openWebPage(String url) {
        try {
            URI uri = new URI(url);
            Desktop desktop = Desktop.isDesktopSupported() ? Desktop.getDesktop() : null;
            if (desktop != null && desktop.isSupported(Desktop.Action.BROWSE)) {
                desktop.browse(uri);
            } else {
                System.err.println("Desktop browsing is not supported on this platform.");
            }
        } catch (Exception e) {
            System.err.println("Error opening web page: " + e.getMessage());
        }
    }

    private static final String[] JOKES = {
        "Why do Java developers wear glasses? Because they don't see sharp.",
        "Why did the programmer quit his job? Because he didn't get arrays.",
        "How many programmers does it take to change a light bulb? None, that's a hardware problem."
    };

    public static String getRandomJoke() {
        Random random = new Random();
        return JOKES[random.nextInt(JOKES.length)];
    }

    public static void main(String[] args) {
        wishMe();
        while (true) {
            String query = takeCommand().toLowerCase();

            if (query.contains("exit")) {
                speak("Goodbye! Have a great day!");
                System.out.println("Exiting program...");
                break;
            } else if (query.contains("play music")) {
                String music_dir = "C:\\Users\\CHETHAN\\Music\\songs"; // Update with your music folder path
                File musicFolder = new File(music_dir);
                if (musicFolder.exists() && musicFolder.isDirectory()) {
                    File[] songs = musicFolder.listFiles((dir, name) -> name.toLowerCase().endsWith(".mp3") || name.toLowerCase().endsWith(".wav"));
                    if (songs != null && songs.length > 0) {
                        System.out.println(songs[0].getName()); // Print the first song name
                        try {
                            Desktop.getDesktop().open(songs[0]);
                            speak("Playing music from your collection.");
                        } catch (IOException e) {
                            System.err.println("Error playing music: " + e.getMessage());
                            speak("Could not play music.");
                        }
                    } else {
                        speak("Your music folder is empty or contains no supported audio files.");
                    }
                } else {
                    speak("Music directory not found. Please update the path.");
                }
            } else if (query.contains("open vscode")) {
                String codePath = "C:\\Users\\CHETHAN\\Downloads\\VSCodeUserSetup-x64-1.91.1\\Code.exe"; // Update with your VS Code path
                File vscodeExecutable = new File(codePath);
                if (vscodeExecutable.exists()) {
                    try {
                        Desktop.getDesktop().open(vscodeExecutable);
                        speak("Opening Visual Studio Code.");
                    } catch (IOException e) {
                        System.err.println("Error opening VS Code: " + e.getMessage());
                        speak("Could not open Visual Studio Code.");
                    }
                } else {
                    speak("Visual Studio Code is not installed or the path is incorrect.");
                }
            } else if (query.contains("open file manager")) {
                try {
                    Desktop.getDesktop().open(new File("C:\\")); // Opens the root directory
                    speak("Opening File Manager.");
                } catch (IOException e) {
                    System.err.println("Error opening File Manager: " + e.getMessage());
                    speak("Could not open File Manager.");
                }
            } else if (query.contains("open gallery")) {
                String gallery_dir = "C:\\Users\\CHETHAN\\Pictures\\gallery"; // Update with your gallery path
                File galleryFolder = new File(gallery_dir);
                if (galleryFolder.exists() && galleryFolder.isDirectory()) {
                    try {
                        Desktop.getDesktop().open(galleryFolder);
                        speak("Opening gallery.");
                    } catch (IOException e) {
                        System.err.println("Error opening gallery: " + e.getMessage());
                        speak("Could not open gallery.");
                    }
                } else {
                    speak("Gallery folder does not exist.");
                }
            } else if (query.contains("tell me a joke")) {
                String joke = getRandomJoke();
                System.out.println(joke);
                speak(joke);
            } else if (query.contains("open notepad")) {
                try {
                    new ProcessBuilder("notepad.exe").start();
                    speak("Opening Notepad.");
                } catch (IOException e) {
                    System.err.println("Error opening Notepad: " + e.getMessage());
                    speak("Could not open Notepad.");
                }
            } else if (query.contains("open calculator") || query.contains("open calc")) {
                try {
                    new ProcessBuilder("calc.exe").start();
                    speak("Opening Calculator.");
                } catch (IOException e) {
                    System.err.println("Error opening Calculator: " + e.getMessage());
                    speak("Could not open Calculator.");
                }
            } else if (query.contains("open youtube")) {
                speak("What should I search on YouTube?");
                String search_query = takeCommand().toLowerCase();
                if (!search_query.equals("none")) {
                    openWebPage("https://www.youtube.com/results?search_query=" + search_query);
                    speak("Here are the results for " + search_query + " on YouTube.");
                }
            } else if (query.contains("open google")) {
                speak("What should I search on Google?");
                String search_query = takeCommand().toLowerCase();
                if (!search_query.equals("none")) {
                    openWebPage("https://www.google.com/search?q=" + search_query);
                    speak("Here are the results for " + search_query + " on Google.");
                }
            } else if (query.contains("wikipedia")) {
                speak("Searching Wikipedia...");
                String wikipediaQuery = query.replace("wikipedia", "").trim();
                String results = searchWikipedia(wikipediaQuery);
                speak("According to Wikipedia");
                System.out.println(results);
                speak(results);
            } else if (query.contains("weather")) {
                String city = query.replace("weather", "").replace("in", "").trim();
                if (city.isEmpty()) {
                    speak("For which city?");
                    city = takeCommand();
                }
                String report = getWeather(city);
                System.out.println(report);
                speak(report);
            } else if (query.contains("set reminder")) {
                // Expected pattern examples:
                // "set reminder in 10 minutes: stretch"
                // "set reminder in 1 minute"
                int minutes = 0;
                String message = "";
                try {
                    String lower = query;
                    int inIdx = lower.indexOf("in ");
                    int minIdx = lower.indexOf("minute");
                    if (inIdx != -1 && minIdx != -1 && minIdx > inIdx + 3) {
                        String numStr = lower.substring(inIdx + 3, minIdx).replaceAll("[^0-9]", "").trim();
                        if (!numStr.isEmpty()) {
                            minutes = Integer.parseInt(numStr);
                        }
                    }
                    int colon = lower.indexOf(":");
                    if (colon != -1 && colon + 1 < lower.length()) {
                        message = lower.substring(colon + 1).trim();
                    }
                } catch (Exception ignored) {}
                setReminderAfterMinutes(minutes, message);
            } else if (query.contains("time")) {
                LocalTime strTime = LocalTime.now();
                speak("The time is " + strTime.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")));
            } else if (query.equals("help") || query.contains("what can you do")) {
                showHelp();
            } else {
                speak("I didn't understand that. Please try again.");
            }
        }
    }
}
