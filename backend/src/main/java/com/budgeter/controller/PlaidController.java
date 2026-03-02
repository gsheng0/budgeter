package com.budgeter.controller;

import com.budgeter.service.PlaidService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/plaid")
@CrossOrigin(origins = "http://localhost:3000")
public class PlaidController {

    private final PlaidService plaidService;

    public PlaidController(PlaidService plaidService) {
        this.plaidService = plaidService;
    }

    @PostMapping("/link-token")
    public Map<String, String> createLinkToken() throws IOException {
        String token = plaidService.createLinkToken();
        return Map.of("linkToken", token);
    }

    @PostMapping("/exchange")
    public ResponseEntity<Void> exchangeToken(@RequestBody Map<String, String> body) throws IOException {
        String publicToken = body.get("publicToken");
        if (publicToken == null) {
            return ResponseEntity.badRequest().build();
        }
        plaidService.exchangePublicToken(publicToken);
        return ResponseEntity.ok().build();
    }
}
