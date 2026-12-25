package com.example.urlreader;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.text.Spanned;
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
        textView.setTextSize(16);
        textView.setTypeface(Typeface.SANS_SERIF);
        textView.setLineSpacing(0f, 1.2f);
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

                            // Convert the downloaded HTML into readable text.
                            result = htmlToReadableText(source.toString());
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

    private String htmlToReadableText(String html) {
        // Remove scripts, styles, and HTML comments before parsing.
        html = html.replaceAll(
                "(?is)<script\\b[^>]*>.*?</script>",
                " "
        );

        html = html.replaceAll(
                "(?is)<style\\b[^>]*>.*?</style>",
                " "
        );

        html = html.replaceAll(
                "(?is)<!--.*?-->",
                " "
        );

        Spanned parsedHtml;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            parsedHtml = Html.fromHtml(
                    html,
                    Html.FROM_HTML_MODE_LEGACY
            );
        } else {
            parsedHtml = Html.fromHtml(html);
        }

        String readable = parsedHtml.toString();

        // Replace non-breaking spaces with normal spaces.
        readable = readable.replace('\u00A0', ' ');

        // Collapse repeated spaces and tabs.
        readable = readable.replaceAll("[ \\t\\x0B\\f\\r]+", " ");

        // Reduce excessive blank lines.
        readable = readable.replaceAll("\\n\\s*\\n\\s*\\n+", "\n\n");

        return readable.trim();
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
