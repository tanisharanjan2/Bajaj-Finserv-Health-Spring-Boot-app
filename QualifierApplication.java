package com.bfh.qualifier;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

@SpringBootApplication
public class QualifierApplication implements ApplicationRunner {

    @Value("${app.name}") private String name;
    @Value("${app.regNo}") private String regNo;
    @Value("${app.email}") private String email;

    @Value("${app.finalQuery:}") private String finalQuery;

    @Value("${app.generateUrl}") private String generateUrl;
    @Value("${app.submitUrl}") private String submitUrl;

    private final WebClient webClient;

    public QualifierApplication(WebClient webClient) {
        this.webClient = webClient;
    }

    public static void main(String[] args) {
        SpringApplication.run(QualifierApplication.class, args);
    }

    @Bean
    WebClient webClient(WebClient.Builder builder) {
        return builder.build();
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        // 1) Generate webhook + token
        Map<String, Object> payload = Map.of(
                "name", name,
                "regNo", regNo,
                "email", email
        );

        GenerateResponse gen = webClient.post()
                .uri(generateUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                .bodyToMono(GenerateResponse.class)
                .timeout(Duration.ofSeconds(20))
                .block();

        if (gen == null || gen.getAccessToken() == null) {
            System.out.println("Failed to get accessToken. Stopping.");
            return;
        }

        System.out.println("Assigned webhook: " + gen.getWebhook());
        System.out.println("Received accessToken: " + gen.getAccessToken());

        // 2) Decide question based on last two digits of regNo
        int lastTwo = parseLastTwoDigits(regNo);
        String assigned = (lastTwo % 2 == 1) ? "Question 1" : "Question 2";
        System.out.println("Assigned: " + assigned);

        // 3) Solve and store result (developer fills finalQuery in properties)
        if (finalQuery == null || finalQuery.isBlank()) {
            System.out.println("finalQuery is empty. Edit application.properties to set app.finalQuery after solving:");
            System.out.println("Q1: https://drive.google.com/file/d/1IeSI6l6KoSQAFfRihIT9tEDICtoz-G_/view?usp=sharing");
            System.out.println("Q2: https://drive.google.com/file/d/143MR5cLFrlNEuHzzWJ5RHnEW_uijuM9X/view?usp=sharing");
            return;
        }

        // store locally
        Path out = Path.of("solution.txt");
        Files.writeString(out, finalQuery);
        System.out.println("Stored solution at " + out.toAbsolutePath());

        // 4) Submit final SQL query using JWT token in Authorization header
        Map<String, Object> submitBody = Map.of("finalQuery", finalQuery);

        String submitResp = webClient.post()
                .uri(submitUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .headers(h -> h.set("Authorization", gen.getAccessToken()))
                .bodyValue(submitBody)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(20))
                .block();

        System.out.println("Submission response: " + submitResp);
    }

    static int parseLastTwoDigits(String regNo) {
        String digits = regNo.replaceAll("\\D+", "");
        if (digits.length() >= 2) {
            String lastTwo = digits.substring(digits.length() - 2);
            return Integer.parseInt(lastTwo);
        } else if (digits.length() == 1) {
            return Integer.parseInt(digits);
        } else {
            return 0;
        }
    }
}
