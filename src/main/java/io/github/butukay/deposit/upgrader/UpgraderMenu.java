package io.github.butukay.deposit.upgrader;

import io.github.butukay.deposit.menu.CasinoAction;
import io.github.butukay.deposit.menu.CasinoMenu;
import io.github.butukay.deposit.menu.CasinoMenus;
import io.github.butukay.deposit.menu.CasinoState.Error;
import io.github.butukay.deposit.menu.CasinoState.Phase;
import io.github.butukay.deposit.menu.OpenData;
import io.github.butukay.deposit.price.ServerPrices;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class UpgraderMenu extends CasinoMenu {
    private final IntUnaryOperator nextInt;
    private ItemStack reward = ItemStack.EMPTY;
    private int angle;
    private int ticks;

    public UpgraderMenu(int id, Inventory inventory, OpenData data, IntUnaryOperator nextInt) {
        super(CasinoMenus.UPGRADER.get(), id, inventory, data, -1, UpgradeTargets::validStake, 41, 38);
        this.nextInt = nextInt;
    }

    public static Predicate<ServerPlayer> opener() {
        return player -> CasinoMenus.open(player, "upgrader", UpgraderMenu::new);
    }

    @Override
    protected void act(ServerPlayer player, CasinoAction action) {
        if (action.verb() != CasinoAction.UPGRADE || !state().phase().stakeUnlocked()) return;
        if (!matchesStake(player, action)) {
            reject(player, Error.INVALID_STAKE);
            return;
        }
        var level = player.serverLevel();
        var prices = ServerPrices.current(player.server);
        Item item = BuiltInRegistries.ITEM.byId(action.targetRawId());
        ItemStack target = item != null && item != Items.AIR && prices.eligible(item)
                ? UpgradeTargets.create(item, action.targetCount(), action.variantRawId(), action.variantLevel(),
                        level.registryAccess(), level.enabledFeatures()) : ItemStack.EMPTY;
        if (target.isEmpty()) {
            reject(player, Error.INVALID_TARGET);
            return;
        }

        int chance = UpgradeRules.chanceBps(prices.stackCents(stake()), prices.stackCents(target));
        takeStake();
        angle = nextInt.applyAsInt(UpgradeRules.FULL_TURN);
        reward = UpgradeRules.won(angle, chance) ? target : ItemStack.EMPTY;
        ticks = UpgradeRules.ANIMATION_TICKS;
        transition(player, Phase.ANIMATING, chance, angle, ticks);
    }

    @Override
    protected void tickRound(ServerPlayer player) {
        if (ticks > 0 && --ticks == 0) finish(player);
    }

    @Override
    protected void settleOnClose(ServerPlayer player) {
        if (ticks > 0) finish(player);
    }

    private void finish(ServerPlayer player) {
        ticks = 0;
        ItemStack payout = reward;
        reward = ItemStack.EMPTY;
        boolean won = !payout.isEmpty();
        if (won) award(payout);
        transition(player, won ? Phase.WON : Phase.LOST, state().gameValue(), angle, 0);
    }
}
