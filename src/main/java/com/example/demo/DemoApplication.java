package com.example.demo;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@SpringBootApplication
public class DemoApplication implements CommandLineRunner {

    private final RestTemplate restTemplate = new RestTemplate();

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        System.out.println(">>> Inside run method, starting flow <<<");

        // Step 1: Call generateWebhook API
        String url = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";
        System.out.println("Calling: " + url);

        Map<String, String> requestBody = new HashMap<>();
        requestBody.put("name", "John Doe");          // 🔹 change to your name
        requestBody.put("regNo", "REG12346");         // 🔹 change to your RegNo
        requestBody.put("email", "john@example.com"); // 🔹 change to your email

        ResponseEntity<Map> response = restTemplate.postForEntity(url, requestBody, Map.class);

        System.out.println("Raw Response: " + response);
        System.out.println("Response Body: " + response.getBody());

        if (response.getBody() == null) {
            System.out.println("❌ API returned NULL body. Check network / URL.");
            return;
        }

        // print all keys
        response.getBody().forEach((k, v) -> System.out.println("Key: " + k + " | Value: " + v));

        // Try both possible keys: webhookUrl and webhook
        String webhookUrl = (String) response.getBody().get("webhookUrl");
        if (webhookUrl == null) {
            webhookUrl = (String) response.getBody().get("webhook");
        }

        String accessToken = (String) response.getBody().get("accessToken");

        System.out.println("✅ Webhook URL: " + webhookUrl);
        System.out.println("✅ Access Token: " + accessToken);

        if (webhookUrl == null || webhookUrl.isBlank()) {
            System.out.println("❌ Webhook URL is missing in response. Cannot continue.");
            return;
        }

        // Step 2: SQL query from Question 2
        String finalQuery =
                "SELECT e1.EMP_ID, e1.FIRST_NAME, e1.LAST_NAME, d.DEPARTMENT_NAME, " +
                "COUNT(e2.EMP_ID) AS YOUNGER_EMPLOYEES_COUNT " +
                "FROM EMPLOYEE e1 " +
                "JOIN DEPARTMENT d ON e1.DEPARTMENT = d.DEPARTMENT_ID " +
                "LEFT JOIN EMPLOYEE e2 ON e1.DEPARTMENT = e2.DEPARTMENT " +
                "AND e2.DOB > e1.DOB " +
                "GROUP BY e1.EMP_ID, e1.FIRST_NAME, e1.LAST_NAME, d.DEPARTMENT_NAME " +
                "ORDER BY e1.EMP_ID DESC";

        // Step 3: Submit final query
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", accessToken);

        Map<String, String> finalBody = new HashMap<>();
        finalBody.put("finalQuery", finalQuery);

        HttpEntity<Map<String, String>> entity = new HttpEntity<>(finalBody, headers);

        try {
            ResponseEntity<String> submitResponse =
                    restTemplate.postForEntity(webhookUrl, entity, String.class);

            System.out.println("✅ Submit Response: " + submitResponse.getBody());
        } catch (Exception e) {
            System.out.println("❌ Error while submitting query: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
