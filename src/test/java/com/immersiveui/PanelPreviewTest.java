package com.immersiveui;

import com.immersiveui.BuffTracker.Buff;
import com.immersiveui.BuffTracker.State;
import com.immersiveui.StatusEffects.Effect;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

import static org.junit.Assert.*;

public class PanelPreviewTest
{
    private final PanelPreview preview = new PanelPreview();

    @Test
    public void everyBuffAppearsCountsDownAndLeaves()
    {
        for (Buff buff : Buff.values())
        {
            Set<State> seen = EnumSet.noneOf(State.class);
            State last = null;
            int left = 0;
            for (int tick = 0; tick < PanelPreview.LOOP; tick++)
            {
                preview.update(true, 500 + tick);
                State state = preview.state(buff, 3);
                if (state == last && (state == State.ACTIVE || state == State.COOLDOWN))
                    assertEquals(left - 1, preview.remaining(buff));
                left = preview.remaining(buff);
                if (state == State.ACTIVE || state == State.COOLDOWN) assertTrue(left > 0);
                last = state;
                seen.add(state);
            }
            assertTrue(buff.name(), seen.contains(State.READY));
            assertEquals(buff.name(), State.NONE, last);
        }
    }

    @Test
    public void amountsFollowEachHitAndNeverRunOutEarly()
    {
        assertEquals(List.of(6, 5), amounts(Effect.POISON));
        assertEquals(List.of(6, 8, 10, 12), amounts(Effect.VENOM));
        assertEquals(List.of(12, 10, 6), amounts(Effect.CORRUPTION));
        assertEquals(List.of(10, 9, 8, 7, 6, 5, 4, 3, 2, 1), amounts(Effect.BURN));
        assertEquals(List.of(0), amounts(Effect.FREEZE));
    }

    private List<Integer> amounts(Effect effect)
    {
        List<Integer> amounts = new ArrayList<>();
        for (int tick = 0; tick < PanelPreview.LOOP; tick++)
        {
            preview.update(true, tick);
            if (preview.remaining(effect) == StatusEffects.INACTIVE) continue;
            int amount = preview.amount(effect);
            if (amounts.isEmpty() || amounts.get(amounts.size() - 1) != amount) amounts.add(amount);
        }
        return amounts;
    }

    @Test
    public void itLoopsAndStartsAgainWhenTurnedOn()
    {
        preview.update(true, 100);
        assertEquals(16, preview.remaining(Effect.FREEZE));
        preview.update(true, 105);
        assertEquals(11, preview.remaining(Effect.FREEZE));
        preview.update(true, 100 + PanelPreview.LOOP);
        assertEquals(16, preview.remaining(Effect.FREEZE));
        preview.update(true, 100 + PanelPreview.LOOP + 9);
        preview.update(false, 210);
        preview.update(true, 211);
        assertEquals(16, preview.remaining(Effect.FREEZE));
    }
}
