package com.example.osvscanner.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.*;

@Service
public class ScanService {

    @Value("${app.packageJsonPath}")
    private String packageJsonPath;
    @Autowired
    private final SlackService slackService;  // assumes you already have SlackService wired

    private Map<String, Object> latest = new HashMap<>();
    private final List<Map<String, Object>> history = new ArrayList<>();

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public ScanService(SlackService slackService) {
        this.slackService = slackService;
    }

    public Map<String, Object> scanOnce() {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> processed = new ArrayList<>();
        int totalVulns = 0;

        try {
            JsonNode root = mapper.readTree(new File(packageJsonPath));

            // Collect both dependencies + devDependencies
            List<JsonNode> sections = new ArrayList<>();
            if (root.has("dependencies")) sections.add(root.get("dependencies"));
            if (root.has("devDependencies")) sections.add(root.get("devDependencies"));

            for (JsonNode deps : sections) {
                Iterator<String> it = deps.fieldNames();
                while (it.hasNext()) {
                    String pkgName = it.next();
                    String version = deps.get(pkgName).asText();

                    // Query OSV API
                    int vulnCount = 0;
                    List<Map<String, String>> vulnDetails = new ArrayList<>();

                    try {
                        String body = String.format("{\"package\":{\"ecosystem\":\"npm\",\"name\":\"%s\"},\"version\":\"%s\"}", pkgName, version);

                        HttpRequest request = HttpRequest.newBuilder()
                                .uri(URI.create("https://api.osv.dev/v1/query"))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(body))
                                .build();

                        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                        JsonNode osvResult = mapper.readTree(response.body());
                        if (osvResult.has("vulns")) {
                            for (JsonNode vuln : osvResult.get("vulns")) {
                                vulnCount++;
                                Map<String, String> vulnInfo = new HashMap<>();
                                vulnInfo.put("id", vuln.get("id").asText());
                                vulnInfo.put("summary", vuln.has("summary") ? vuln.get("summary").asText() : "No summary");
                                if (vuln.has("aliases")) {
                                    vulnInfo.put("aliases", vuln.get("aliases").toString());
                                }
                                if (vuln.has("affected") && vuln.get("affected").isArray()) {
                                    JsonNode affected = vuln.get("affected").get(0);
                                    if (affected.has("ranges")) {
                                        vulnInfo.put("fixedIn", affected.get("ranges").toString());
                                    }
                                }
                                vulnDetails.add(vulnInfo);
                            }
                        }

                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                    Map<String, Object> pkg = new HashMap<>();
                    pkg.put("package", pkgName);
                    pkg.put("version", version);
                    pkg.put("vulnCount", vulnCount);
                    pkg.put("vulnerabilities", vulnDetails);

                    processed.add(pkg);
                    totalVulns += vulnCount;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        result.put("timestamp", Instant.now().toString());
        result.put("processed", processed);
        result.put("totalPackages", processed.size());
        result.put("totalVulns", totalVulns);

        this.latest = result;
        this.history.add(result);

        // Send Slack notification
        if (totalVulns > 0) {
            slackService.sendVulnerabilityReport(processed, totalVulns);
        } else {
            slackService.sendNoVulnMessage();
        }

        return result;
    }

    public Map<String, Object> getLatestScan() {
        return latest;
    }

    public List<Map<String, Object>> getHistory() {
        return history;
    }
}
