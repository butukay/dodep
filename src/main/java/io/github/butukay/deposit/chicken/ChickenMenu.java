package io.github.butukay.deposit.chicken;

import io.github.butukay.deposit.menu.CasinoAction;
import io.github.butukay.deposit.menu.CasinoMenu;
import io.github.butukay.deposit.menu.CasinoMenus;
import io.github.butukay.deposit.menu.CasinoState.Error;
import io.github.butukay.deposit.menu.CasinoState.Phase;
import io.github.butukay.deposit.menu.OpenData;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ChickenMenu extends CasinoMenu {
    private final IntUnaryOperator nextInt;
    private Item wager;
    private int wagerCount;
    private int ticks;
    private boolean crossed;

    public ChickenMenu(int id, Inventory inventory, OpenData data, IntUnaryOperator nextInt) {
        super(CasinoMenus.CHICKEN.get(), id, inventory, data, 0, ChickenRules::validStake);
        this.nextInt = nextInt;
    }

    public static Predicate<ServerPlayer> opener() {
        return player -> CasinoMenus.open(player, "chicken", ChickenMenu::new);
    }

    @Override
    protected void act(ServerPlayer player, CasinoAction action) {
        Phase phase = state().phase();
        int lanes = state().gameValue();
        switch (action.verb()) {
            case CasinoAction.START_CHICKEN -> {
                if (!phase.stakeUnlocked()) return;
                if (!matchesStake(player, action)) {
                    reject(player, Error.INVALID_STAKE);
                    return;
                }
                ItemStack stack = takeStake();
                wager = stack.getItem();
                wagerCount = stack.getCount();
                transition(player, Phase.BETWEEN_LANES, 0, wagerCount, 0);
            }
            case CasinoAction.CROSS -> {
                if (phase != Phase.BETWEEN_LANES) return;
                crossed = nextInt.applyAsInt(ChickenRules.BPS) < ChickenRules.chanceBps(lanes);
                ticks = ChickenRules.CROSS_TICKS;
                transition(player, Phase.ANIMATING, lanes, 0, ChickenRules.CROSS_TICKS);
            }
            case CasinoAction.CASH_OUT -> {
                if (phase == Phase.BETWEEN_LANES && lanes > 0) cashOut(player, lanes);
            }
        }
    }

    @Override
    protected void tickRound(ServerPlayer player) {
        if (ticks > 0 && --ticks == 0) finishCross(player);
    }

    @Override
    protected void settleOnClose(ServerPlayer player) {
        if (state().phase() == Phase.ANIMATING) finishCross(player);
        if (state().phase() == Phase.BETWEEN_LANES) cashOut(player, state().gameValue());
    }

    private void finishCross(ServerPlayer player) {
        ticks = 0;
        int lanes = state().gameValue();
        if (!crossed) {
            wager = null;
            wagerCount = 0;
            transition(player, Phase.LOST, lanes, 0, 0);
        } else if (++lanes == ChickenRules.LANES) {
            cashOut(player, lanes);
        } else {
            transition(player, Phase.BETWEEN_LANES, lanes, ChickenRules.payout(wagerCount, lanes), 0);
        }
    }

    private void cashOut(ServerPlayer player, int lanes) {
        Item item = wager;
        int count = ChickenRules.payout(wagerCount, lanes);
        wager = null;
        wagerCount = 0;
        award(item, count);
        transition(player, Phase.CASHED, lanes, count, 0);
    }
}
