package com.example.backend_service.judge;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OutputComparatorTest {

    @Test
    void ignoresTrailingWhitespaceAndTrailingBlankLines() {
        String actual = "7 4 1   \r\n8 5 2\t\r\n9 6 3\n\n\n";
        String expected = "7 4 1\n8 5 2\n9 6 3\n";
        assertTrue(OutputComparator.isAccepted(actual, expected));
    }

    @Test
    void rejectsWrongAnswerInDifferentOrderOrValue() {
        assertFalse(OutputComparator.isAccepted("1\n1\n1\n", "1\n0\n1\n"));
        assertFalse(OutputComparator.isAccepted("42", "43"));
    }
}
