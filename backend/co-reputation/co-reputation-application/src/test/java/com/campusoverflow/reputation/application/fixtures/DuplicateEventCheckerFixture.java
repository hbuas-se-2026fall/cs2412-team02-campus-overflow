package com.campusoverflow.reputation.application.fixtures;

import java.util.HashSet;
import java.util.Set;

public class DuplicateEventCheckerFixture {
    private final Set<Object> seen = new HashSet<>();

    public boolean isDuplicate(Object event) {
        if (seen.contains(event)) {
            return true;
        }
        seen.add(event);
        return false;
    }
}
