package com.taxscanner.api.controller;

@RestController
public class HomeController {

    @GetMapping("/")
    public String home() {
        return "Welcome to Etims Receipt";
    }
}

