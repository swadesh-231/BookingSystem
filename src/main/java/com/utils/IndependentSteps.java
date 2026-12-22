package com.utils;

import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.function.Consumer;

@Slf4j
public final class IndependentSteps {

    private IndependentSteps() {
    }

    public static void run(String task, List<Long> ids, Consumer<Long> step) {
        for (Long id : ids) {
            try {
                step.accept(id);
            } catch (RuntimeException exception) {
                log.error("Could not {} {}", task, id, exception);
            }
        }
    }
}
