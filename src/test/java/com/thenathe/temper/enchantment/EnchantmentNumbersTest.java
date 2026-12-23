package com.thenathe.temper.enchantment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class EnchantmentNumbersTest {
    private static final double GRAVITY = 0.05;

    @Test
    void braceNeverGoesBelowNothing() {
        assertEquals(1, ShieldEnchantments.braced(0));
        assertEquals(0.4F, ShieldEnchantments.braced(3), 1.0E-6);
        assertEquals(0, ShieldEnchantments.braced(255));
    }

    @Test
    void cushionNeverHeals() {
        assertEquals(0.8F, ElytraEnchantments.cushioned(1), 1.0E-6);
        assertEquals(0.4F, ElytraEnchantments.cushioned(3), 1.0E-6);
        assertEquals(0, ElytraEnchantments.cushioned(255));
    }

    @Test
    void swiftnessNeverSpeedsAGliderUpByItself() {
        assertEquals(0.99, ElytraEnchantments.eased(0.99, 0), 1.0E-9);
        assertEquals(0.9924, ElytraEnchantments.eased(0.99, 3), 1.0E-9);
        assertEquals(1, ElytraEnchantments.eased(0.99, 255), 1.0E-9);
    }

    @Test
    void reflectedArrowsAreAsFastAsTheyCameAtMaximum() {
        assertEquals(0.7, ShieldEnchantments.reflectedShare(1), 1.0E-9);
        assertEquals(1, ShieldEnchantments.reflectedShare(3), 1.0E-9);
    }

    /** How far off the target an arrow is when it has covered the distance. */
    private static double miss(Vec3 target, double speed) {
        Vec3 movement = ShieldEnchantments.aim(target, speed, GRAVITY).normalize().scale(speed);
        double ticks = target.horizontalDistance() / movement.horizontalDistance();
        return Math.abs(movement.y * ticks - GRAVITY * ticks * ticks / 2 - target.y);
    }

    @Test
    void aimMakesUpForTheFall() {
        for (double distance : new double[] {2, 6, 12, 18}) {
            for (double height : new double[] {-3, 0, 3}) {
                double miss = miss(new Vec3(distance, height, 0), 1.4);
                assertTrue(miss < 0.6, distance + " away and " + height + " up it misses by " + miss);
            }
        }
    }

    @Test
    void aimAlwaysGivesADirection() {
        for (Vec3 target : new Vec3[] {new Vec3(0, 5, 0), new Vec3(0, -5, 0), new Vec3(500, 0, 0), new Vec3(3, 40, 4)}) {
            Vec3 direction = ShieldEnchantments.aim(target, 0.7, GRAVITY);
            assertTrue(direction.isFinite() && direction.length() > 0, target + " gives " + direction);
        }
    }

    @Test
    void swiftnessLearnsAPointEveryHundredBlocks() {
        Swiftness.Journey journey = new Swiftness.Journey();
        assertEquals(0, journey.pointsAt(new Vec3(1000, 0, 0)), "where it starts doesn't count");
        assertEquals(0, journey.pointsAt(new Vec3(1060, 0, 0)));
        assertEquals(1, journey.pointsAt(new Vec3(1060, 60, 0)));
        assertEquals(0, journey.pointsAt(new Vec3(9000, 60, 0)), "a teleport doesn't count");
        assertEquals(0, journey.pointsAt(null));
        assertEquals(0, journey.pointsAt(new Vec3(9100, 60, 0)), "nor does a stretch covered some other way");
        assertEquals(1, journey.pointsAt(new Vec3(9180, 60, 0)), "but what was left over still does");
    }
}
