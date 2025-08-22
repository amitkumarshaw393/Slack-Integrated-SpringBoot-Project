package com.example.osvscanner.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

@Service
public class SlackService {

    @Value("${slack.bot.token}")
    private String slackBotToken;

    @Value("${slack.channel.id}")
    private String slackChannelId;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    /**
     * Send vulnerabilities found to Slack channel
     */
    public void sendVulnerabilityReport(List<Map<String, Object>> processed, int totalVulns) {
        StringBuilder sb = new StringBuilder();
        sb.append(":rotating_light: *Vulnerabilities Found!* :rotating_light:\n");
        sb.append("Total Vulnerabilities: ").append(totalVulns).append("\n\n");

        for (Map<String, Object> pkg : processed) {
            int count = (int) pkg.get("vulnCount");
            if (count > 0) {
                sb.append("*Package:* ").append(pkg.get("package"))
                        .append("  (").append(pkg.get("version")).append(")\n");
                sb.append("Vulnerabilities: ").append(count).append("\n");

                @SuppressWarnings("unchecked")
                List<Map<String, String>> vulns = (List<Map<String, String>>) pkg.get("vulnerabilities");
                for (Map<String, String> vuln : vulns) {
                    sb.append(" - ").append(vuln.get("id"))
                      .append(": ").append(vuln.getOrDefault("summary", "No summary")).append("\n");
                }
                sb.append("\n");
            }
        }

        sendMessage(sb.toString());
    }

    /**
     * Send safe message if no vulns
     */
    public void sendNoVulnMessage() {
        String msg = ":white_check_mark: All scanned packages are free from vulnerabilities!";
        sendMessage(msg);
    }

    /**
     * Low-level Slack API call
     */
    private void sendMessage(String text) {
        try {
            String payload = "{ \"channel\": \"" + slackChannelId + "\", \"text\": " + quote(text) + " }";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://slack.com/api/chat.postMessage"))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .header("Authorization", "Bearer " + slackBotToken)
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("Slack response: " + response.body());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String quote(String text) {
        return "\"" + text.replace("\"", "\\\"") + "\"";
    }
}
