package net.krusher.datalinks.web.common;

import java.time.Duration;
import java.util.regex.Pattern;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.Setter;
import net.krusher.datalinks.domain.exception.EngineException;
import net.krusher.datalinks.domain.exception.ErrorType;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

@ApplicationScoped
@Setter
public class CaptchaHelper {

    @ConfigProperty(name = "google.recaptcha.key.site")
    String site;

    @ConfigProperty(name = "google.recaptcha.key.secret")
    String secret;

    private static final String SERVICE_URL = "https://www.google.com/recaptcha/api/siteverify";
    private static final Pattern SUCCESS = Pattern.compile("\"success\"\\s*:\\s*true");
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    public boolean checkCaptcha(String response, String remoteIP) {
        if (response == null || response.isBlank()) {
            return false;
        }
        String form = "secret=" + encode(secret) + "&response=" + encode(response) + "&remoteip=" + encode(remoteIP);
        HttpRequest request = HttpRequest.newBuilder(URI.create(SERVICE_URL))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build()) {
            return SUCCESS.matcher(client.send(request, HttpResponse.BodyHandlers.ofString()).body()).find();
        } catch (IOException e) {
            throw new EngineException(ErrorType.CAPTCHA_ERROR, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EngineException(ErrorType.CAPTCHA_ERROR, e);
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

}
