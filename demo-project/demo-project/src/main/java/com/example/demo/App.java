package com.example.demo;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.*;

@SpringBootApplication
public class App implements CommandLineRunner {

    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
    }

    @Override
    public void run(String... args) throws Exception {

        RestTemplate rest = new RestTemplate();
        String registerUrl = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

        Map<String, String> registrationPayload = new HashMap<>();
        registrationPayload.put("name", "T.S.Aditya");
        registrationPayload.put("regNo", "22BCE7451");
        registrationPayload.put("email", "t.s.aditya35@gmail.com");

        System.out.println("=== Registration Request ===");
        System.out.println("Endpoint: " + registerUrl);
        System.out.println("Body: " + registrationPayload);

        try {
            ResponseEntity<Map> registerResponse = rest.postForEntity(registerUrl, registrationPayload, Map.class);
            Map responseBody = registerResponse.getBody();

            System.out.println("\n--- Registration Response ---");
            System.out.println("Response JSON: " + responseBody);

            if (responseBody != null) {

                String accessToken = (String) responseBody.get("accessToken");
                String webhookUrl = (String) responseBody.get("webhook");

                System.out.println("\nExtracted Values:");
                System.out.println("Access Token: " + accessToken);
                System.out.println("Webhook URL: " + webhookUrl);

                String finalQuery = """
                    WITH Filtered_Salaries AS (
                        SELECT 
                            EMP_ID, 
                            SUM(AMOUNT) AS Total_Salary
                        FROM PAYMENTS
                        WHERE DAY(PAYMENT_TIME) <> 1
                        GROUP BY EMP_ID
                    ),
                    Employee_Details AS (
                        SELECT 
                            d.DEPARTMENT_NAME,
                            fs.Total_Salary AS SALARY,
                            CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) AS EMPLOYEE_NAME,
                            TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE,
                            DENSE_RANK() OVER (
                                PARTITION BY d.DEPARTMENT_ID 
                                ORDER BY fs.Total_Salary DESC
                            ) AS Salary_Rank
                        FROM EMPLOYEE e
                        JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID
                        JOIN Filtered_Salaries fs ON e.EMP_ID = fs.EMP_ID
                    )
                    SELECT 
                        DEPARTMENT_NAME,
                        SALARY,
                        EMPLOYEE_NAME,
                        AGE
                    FROM Employee_Details
                    WHERE Salary_Rank = 1;
                """;

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.set("Authorization", accessToken);

                Map<String, String> queryPayload = new HashMap<>();
                queryPayload.put("finalQuery", finalQuery);

                System.out.println("\n=== Submitting SQL Query ===");
                System.out.println("Webhook: " + webhookUrl);
                System.out.println("Auth Token: " + accessToken);

                HttpEntity<Map> entity = new HttpEntity<>(queryPayload, headers);

                ResponseEntity<String> queryResponse = rest.postForEntity(webhookUrl, entity, String.class);

                System.out.println("\n--- Query Response ---");
                System.out.println("Result: " + queryResponse.getBody());
            }
        } 
        catch (Exception ex) {
            System.out.println("\nAn error occurred while executing the workflow:");
            ex.printStackTrace();
        }
    }
}
