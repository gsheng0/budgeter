package com.budgeter.controller;

import com.budgeter.service.PlaidService;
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
    public void exchangeToken(@RequestBody Map<String, String> body) throws IOException {
        plaidService.exchangePublicToken(body.get("publicToken"));
    }
}
