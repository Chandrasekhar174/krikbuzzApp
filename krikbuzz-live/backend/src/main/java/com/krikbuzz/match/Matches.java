package com.krikbuzz.match;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class Matches {
    public static void check(String id) {
        if (!"demo".equals(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found");
    }
}
