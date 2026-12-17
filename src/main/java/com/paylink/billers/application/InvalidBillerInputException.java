package com.paylink.billers.application;

import java.util.List;

/** What the customer typed does not fit the service, for example a short meter number. */
public class InvalidBillerInputException extends RuntimeException {

    private final List<String> problems;

    public InvalidBillerInputException(List<String> problems) {
        super(String.join("; ", problems));
        this.problems = List.copyOf(problems);
    }

    public List<String> getProblems() {
        return problems;
    }
}
