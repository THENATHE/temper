package com.thenathe.temper.config;

import com.thenathe.temper.repair.RepairTable;
import com.thenathe.temper.silktouch.PickedUpBlocks;
import java.util.ArrayList;
import java.util.List;

/** Looks for ids and tags in the settings that nothing goes by. Tags are only known once a world has loaded. */
public final class UnknownNames {
    private UnknownNames() {
    }

    /** What is wrong, as sentences for whoever looks after the server. */
    public static List<String> problems() {
        List<String> problems = new ArrayList<>();
        RepairTable.unknownNames().forEach(name -> problems.add(Settings.REPAIR_OVERRIDES.key() + ": there is no item " + name));
        PickedUpBlocks.unknownNames().forEach(name -> problems.add(Settings.SILK_TOUCH_PINNACLE_BLOCKS.key() + ": there is no block " + name));
        return problems;
    }
}
