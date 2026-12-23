package com.controller;

import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@TestComponent
@RestController
public class SampleController {

    @GetMapping("/sample/object")
    ResponseEntity<Sample> object() {
        return ResponseEntity.ok(new Sample("Taj"));
    }

    @GetMapping("/sample/list")
    ResponseEntity<List<Sample>> list() {
        return ResponseEntity.ok(List.of(new Sample("Taj"), new Sample("Oberoi")));
    }

    @GetMapping("/sample/nothing")
    ResponseEntity<Void> nothing() {
        return ResponseEntity.noContent().build();
    }

    record Sample(String name) {
    }
}
