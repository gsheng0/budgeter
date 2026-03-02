package com.budgeter.controller;

import com.budgeter.service.SyncService;
import org.springframework.web.bind.annotation.*;

import com.internal.sheets.exception.SheetsWrapperException;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/sync")
@CrossOrigin(origins = "http://localhost:3000")
public class SyncController {

    private final SyncService syncService;

    public SyncController(SyncService syncService) {
        this.syncService = syncService;
    }

    @PostMapping
    public Map<String, String> sync() throws IOException, SheetsWrapperException {
        syncService.syncAll();
        return Map.of("status", "ok");
    }
}
