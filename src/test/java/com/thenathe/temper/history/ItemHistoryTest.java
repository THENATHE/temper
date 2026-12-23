package com.thenathe.temper.history;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

class ItemHistoryTest {
    @Test
    void onlyWhatHappenedIsStored() {
        assertEquals("{}", ItemHistory.CODEC.encodeStart(JsonOps.INSTANCE, ItemHistory.NONE).getOrThrow().toString());
        ItemHistory history = ItemHistory.NONE.withUse(3, 0).withRepair();
        assertEquals(JsonParser.parseString("{\"blocks\": 3, \"repairs\": 1}"), ItemHistory.CODEC.encodeStart(JsonOps.INSTANCE, history).getOrThrow());
        assertEquals(history, ItemHistory.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"blocks\": 3, \"repairs\": 1}")).getOrThrow());
    }

    @Test
    void theFirstNameStays() {
        assertEquals("Ann", ItemHistory.NONE.withName("Ann").withName("Bob").namedBy());
    }

    @Test
    void countsStopAtTheLargestNumber() {
        assertEquals(Integer.MAX_VALUE, new ItemHistory(Integer.MAX_VALUE, 0, 0, 0, "").withUse(5, 0).blocks());
    }
}
