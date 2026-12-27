package com.thenathe.temper.client.wheel;

import com.thenathe.temper.client.wheel.ChooserOption.Mark;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Which options stand in which part of the menu, by their places in the list. One that is on and has a rival at rest can
 * be in both: it can make way for the other, or be switched off.
 *
 * @param switchBetween those that can take each other's place, with the ones that are on now
 * @param toggle        those that go on and off by themselves
 */
record MenuSections(List<Integer> switchBetween, List<Integer> toggle) {
    static MenuSections of(List<ChooserOption> options) {
        List<Integer> switchBetween = IntStream.range(0, options.size()).filter(index -> {
            ChooserOption option = options.get(index);
            return canComeIn(option) || option.rivals().stream().map(options::get).anyMatch(MenuSections::canComeIn);
        }).boxed().toList();
        List<Integer> toggle = IntStream.range(0, options.size())
                .filter(index -> options.get(index).mark() != Mark.RESTING && options.get(index).canChoose()).boxed().toList();
        return new MenuSections(switchBetween, toggle);
    }

    private static boolean canComeIn(ChooserOption option) {
        return option.mark() == Mark.RESTING && option.canChoose();
    }
}
