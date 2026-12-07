package io.github.butukay.deposit.menu;

import io.github.butukay.deposit.network.DepositNetwork;
import io.github.butukay.deposit.price.ServerPrices;
import java.util.ArrayDeque;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public abstract class CasinoMenu extends AbstractContainerMenu {
    public static final int WIDTH = 288, HEIGHT = 246, TOP_HEIGHT = 145;
    public static final int INV_PANEL_X = 56, INV_PANEL_Y = 150, INV_PANEL_W = 176, INV_PANEL_H = 96;
    public static final int STAKE_X = 18, STAKE_Y = 117, INVENTORY_X = 64, INVENTORY_Y = 165;

    private final SimpleContainer stake = new SimpleContainer(1);
    private ArrayDeque<OwedReward> overflow;
    private final Predicate<ItemStack> allowedStack;
    private Predicate<Item> clientEligibility = item -> false;
    private CasinoState state;
    private long receivedAt;
    private boolean closed;

    protected CasinoMenu(MenuType<?> type, int id, Inventory inventory, OpenData data, int initialDetail,
                         Predicate<ItemStack> allowedStack) {
        this(type, id, inventory, data, initialDetail, allowedStack, STAKE_X, STAKE_Y);
    }

    protected CasinoMenu(MenuType<?> type, int id, Inventory inventory, OpenData data, int initialDetail,
                         Predicate<ItemStack> allowedStack, int stakeX, int stakeY) {
        super(type, id);
        this.allowedStack = allowedStack;
        state = CasinoState.ready(id, data.sessionId(), initialDetail);
        addSlot(new Slot(stake, 0, stakeX, stakeY) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isActive() && accepts(inventory.player, stack);
            }

            @Override
            public boolean mayPickup(Player player) {
                return isActive();
            }

            @Override
            public boolean isActive() {
                return state.phase().stakeUnlocked();
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 58));
        }
    }

    public final CasinoState state() {
        return state;
    }

    public final long receivedAt() {
        return receivedAt;
    }

    public final ItemStack stake() {
        return stake.getItem(0);
    }

    public final void bindClientEligibility(Predicate<Item> eligibility) {
        clientEligibility = eligibility;
    }

    public final void applyState(CasinoState update) {
        if (update.containerId() != containerId || update.sessionId() != state.sessionId() || update.revision() < state.revision()) return;
        state = update;
        receivedAt = System.nanoTime();
    }

    public final void handleAction(ServerPlayer player, CasinoAction action) {
        if (closed || !stillValid(player) || action.containerId() != containerId || action.sessionId() != state.sessionId()
                || action.revision() != state.revision()) return;
        act(player, action);
    }

    protected abstract void act(ServerPlayer player, CasinoAction action);
    protected abstract void tickRound(ServerPlayer player);
    protected abstract void settleOnClose(ServerPlayer player);

    public final void tick(ServerPlayer player) {
        if (closed) return;
        tickRound(player);
        if (state.phase().stakeUnlocked() && stake().isEmpty() && hasOverflow()) {
            stake.setItem(0, takeOverflowStack());
        }
    }

    protected final boolean matchesStake(ServerPlayer player, CasinoAction action) {
        ItemStack stack = stake();
        return action.stakeRawId() == Item.getId(stack.getItem()) && action.stakeCount() == stack.getCount()
                && action.stakeDamage() == stack.getDamageValue() && accepts(player, stack);
    }

    private boolean accepts(Player player, ItemStack stack) {
        return !stack.isEmpty() && allowedStack.test(stack) && (player instanceof ServerPlayer serverPlayer
                ? ServerPrices.current(serverPlayer.server).eligible(stack.getItem()) : clientEligibility.test(stack.getItem()));
    }

    protected final ItemStack takeStake() {
        return stake.removeItemNoUpdate(0);
    }

    protected final void transition(ServerPlayer player, CasinoState.Phase phase, int value, int detail, int ticks) {
        state = new CasinoState(containerId, state.sessionId(), state.revision() + 1, phase, value, detail, ticks, CasinoState.Error.NONE);
        if (!closed) sendState(player);
    }

    protected final void reject(ServerPlayer player, CasinoState.Error error) {
        DepositNetwork.sendToPlayer(player, new CasinoState(containerId, state.sessionId(), state.revision(), state.phase(),
                state.gameValue(), state.detail(), state.animationTicks(), error));
    }

    final void sendState(ServerPlayer player) {
        DepositNetwork.sendToPlayer(player, state);
    }

    protected final void award(ItemStack stack) {
        stake.setItem(0, stack);
    }

    protected final void award(Item item, int count) {
        int shown = Math.min(count, item.getMaxStackSize());
        award(new ItemStack(item, shown));
        if (shown == count) return;
        if (overflow == null) overflow = new ArrayDeque<>();
        OwedReward last = overflow.peekLast();
        if (last != null && last.item == item) last.count += count - shown;
        else overflow.addLast(new OwedReward(item, count - shown));
    }

    private boolean hasOverflow() {
        return overflow != null && !overflow.isEmpty();
    }

    private ItemStack takeOverflowStack() {
        OwedReward next = overflow.getFirst();
        int count = (int) Math.min(next.count, next.item.getMaxStackSize());
        next.count -= count;
        if (next.count == 0) overflow.removeFirst();
        return new ItemStack(next.item, count);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty()) player.getInventory().placeItemBackInInventory(stack);
    }

    @Override
    public final void removed(Player player) {
        if (closed) return;
        closed = true;
        if (player instanceof ServerPlayer serverPlayer) {
            settleOnClose(serverPlayer);
            if (serverPlayer.hasDisconnected()) {
                give(serverPlayer, takeStake());
                ItemStack carried = getCarried();
                setCarried(ItemStack.EMPTY);
                give(serverPlayer, carried);
            } else {
                clearContainer(player, stake);
            }
            while (hasOverflow()) give(serverPlayer, takeOverflowStack());
        }
        super.removed(player);
    }

    @Override
    public final boolean stillValid(Player player) {
        return player.isAlive() && !player.isRemoved() && !player.isCreative() && !player.isSpectator();
    }

    @Override
    public final ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == 0 ? !moveItemStackTo(stack, 1, slots.size(), true) : !moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    private static final class OwedReward {
        final Item item;
        long count;

        OwedReward(Item item, long count) {
            this.item = item;
            this.count = count;
        }
    }
}
