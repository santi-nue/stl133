package com.example.urlreader;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final String URL_FILE_NAME = "url.txt";
    private static final String DEFAULT_URL = "https://example.com";

    private TextView textView;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        textView = new TextView(this);
        textView.setTextSize(14);
        textView.setTypeface(Typeface.MONOSPACE);
        textView.setPadding(24, 24, 24, 24);
        textView.setTextIsSelectable(true);
        textView.setText("Loading...");

        setContentView(textView);

        loadPageFromFile();
    }

    private File getUrlFile() {
        File directory = getExternalFilesDir(null);

        if (directory == null) {
            directory = getFilesDir();
        }

        return new File(directory, URL_FILE_NAME);
    }

    private void loadPageFromFile() {
        executor.execute(() -> {
            String result = "";
            HttpURLConnection connection = null;

            try {
                File urlFile = getUrlFile();

                if (!urlFile.exists()) {
                    File parent = urlFile.getParentFile();

                    if (parent != null) {
                        parent.mkdirs();
                    }

                    FileWriter writer = new FileWriter(urlFile);
                    writer.write(DEFAULT_URL + "\n");
                    writer.close();

                    result = "URL file created:\n\n"
                            + urlFile.getAbsolutePath()
                            + "\n\nEdit this file, then reopen the app.";
                } else {
                    String pageUrl = readFirstLine(urlFile);

                    if (pageUrl.isEmpty()) {
                        result = "The URL file is empty:\n\n"
                                + urlFile.getAbsolutePath();
                    } else if (!pageUrl.startsWith("https://")) {
                        result = "Only HTTPS URLs are allowed.\n\n"
                                + "Found: " + pageUrl;
                    } else {
                        URL url = new URL(pageUrl);

                        connection =
                                (HttpURLConnection) url.openConnection();

                        connection.setRequestMethod("GET");
                        connection.setConnectTimeout(10000);
                        connection.setReadTimeout(15000);
                        connection.setInstanceFollowRedirects(true);

                        int statusCode = connection.getResponseCode();
                        InputStream inputStream;

                        if (statusCode >= 200 && statusCode < 300) {
                            inputStream = connection.getInputStream();
                        } else {
                            inputStream = connection.getErrorStream();
                        }

                        if (inputStream == null) {
                            result = "HTTP error: " + statusCode;
                        } else {
                            BufferedReader reader = new BufferedReader(
                                    new InputStreamReader(
                                            inputStream,
                                            StandardCharsets.UTF_8
                                    )
                            );

                            StringBuilder source = new StringBuilder();
                            String line;

                            while ((line = reader.readLine()) != null) {
                                source.append(line).append('\n');
                            }

                            reader.close();
                            result = source.toString();
                        }
                    }
                }

            } catch (Exception e) {
                result = "Error: " + e.getMessage();
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

            final String output = result;

            mainHandler.post(() -> textView.setText(output));
        });
    }

    private String readFirstLine(File file) throws Exception {
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        new FileInputStream(file),
                        StandardCharsets.UTF_8
                )
        );

        String line = reader.readLine();
        reader.close();

        if (line == null) {
            return "";
        }

        return line.trim();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
