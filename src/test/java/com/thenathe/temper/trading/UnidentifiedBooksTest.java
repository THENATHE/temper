package com.thenathe.temper.trading;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.thenathe.temper.trading.UnidentifiedBooks.Terms;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class UnidentifiedBooksTest {
    @Test
    void betterLibrariansAskLessAndHaveMore() {
        List<Terms> terms = IntStream.rangeClosed(1, 4).mapToObj(UnidentifiedBooks::terms).toList();
        assertEquals(List.of(new Terms(19, 1, 12), new Terms(17, 2, 30), new Terms(15, 3, 40), new Terms(12, 4, 45)), terms);
    }

    @Test
    void levelsTheGameDoesntHaveCountAsTheNearest() {
        assertEquals(UnidentifiedBooks.terms(1), UnidentifiedBooks.terms(0));
        assertEquals(UnidentifiedBooks.terms(4), UnidentifiedBooks.terms(5));
    }
}
