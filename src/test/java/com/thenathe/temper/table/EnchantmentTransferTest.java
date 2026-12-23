package com.thenathe.temper.table;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EnchantmentTransferTest {
    @Test
    void thePriceGrowsWithTheLevel() {
        assertEquals(5, EnchantmentTransfer.price(1, 5, 100));
        assertEquals(12, EnchantmentTransfer.price(4, 3, 100));
        assertEquals(3, EnchantmentTransfer.price(1, 5, 50));
        assertEquals(0, EnchantmentTransfer.price(8, 5, 0));
    }

    @Test
    void progressKeepsItsShareOfTheWay() {
        assertEquals(10, EnchantmentTransfer.sameShare(200, 400, 20));
        assertEquals(200, EnchantmentTransfer.sameShare(10, 20, 400));
        assertEquals(0, EnchantmentTransfer.sameShare(0, 20, 400));
    }

    @Test
    void progressNeverBecomesALevel() {
        assertEquals(19, EnchantmentTransfer.sameShare(500, 400, 20));
        assertEquals(0, EnchantmentTransfer.sameShare(3, 4, 1));
    }
}
