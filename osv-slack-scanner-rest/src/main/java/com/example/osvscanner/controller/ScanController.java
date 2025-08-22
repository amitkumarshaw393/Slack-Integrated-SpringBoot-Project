package com.example.osvscanner.controller;

import com.example.osvscanner.service.ScanService;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
@RestController
@RequestMapping("/api/scan")
public class ScanController {

    private final ScanService scanService;

    public ScanController(ScanService scanService) {
        this.scanService = scanService;
    }
   // @Scheduled(fixedRate = 10000, initialDelay = 0) // run immediately, then every 10s
    @PostMapping("/manual")
    public ResponseEntity<Map<String,Object>> manualScan() {
        return ResponseEntity.ok(scanService.scanOnce());
    }

    @GetMapping("/latest")
    public ResponseEntity<?> latest() {
        return ResponseEntity.ok(scanService.getLatestScan());
    }

    @GetMapping("/history")
    public ResponseEntity<?> history() {
        return ResponseEntity.ok(scanService.getHistory());
    }
}
