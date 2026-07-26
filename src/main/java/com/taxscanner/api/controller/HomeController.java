package com.taxscanner.api.controller;

import org.springframework.web.bind.annotation.GetMapping;

@RestController
public class HomeController {

    @GetMapping

    public String home() {
        return "Welcome to Etims Receipt";
    }
}

