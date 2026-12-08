package io.github.butukay.deposit.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.butukay.deposit.client.price.ClientPrices;
import io.github.butukay.deposit.menu.CasinoAction;
import io.github.butukay.deposit.menu.CasinoState.Error;
import io.github.butukay.deposit.menu.CasinoState.Phase;
import io.github.butukay.deposit.price.PriceTable;
import io.github.butukay.deposit.upgrader.UpgradeRules;
import io.github.butukay.deposit.upgrader.UpgradeTargets;
import io.github.butukay.deposit.upgrader.UpgraderMenu;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.Enchantment;

public final class UpgraderScreen extends CasinoScreen<UpgraderMenu> {
    private static final int CENTER = 144;
    private static final int CARD_W = 82, CARD_TOP = 22, CARD_BOTTOM = 114, CARD_H = CARD_BOTTOM - CARD_TOP;
    private static final int STAKE_CARD = 8, TARGET_CARD = 198;
    private static final int STAKE_SLOT_X = 41, STAKE_SLOT_Y = 38;
    private static final int TARGET_SLOT_X = 231, TARGET_SLOT_Y = 38;
    private static final int WHEEL_Y = 68;
    private static final int AMOUNT_Y = 82, AMOUNT_H = 12, BAR_X = TARGET_CARD + 8, BAR_W = CARD_W - 16, BAR_Y = 98, BAR_H = 5;
    private static final int ROW_Y = 118, ROW_H = 20;

    private static final int PICKER_X = 8, PICKER_Y = 18, PICKER_W = 272, PICKER_H = 220;
    private static final int FILTER_Y = 43, FILTER_H = 15, FILTER_W = 50, FILTER_STEP = 52;
    private static final int GRID_X = 14, GRID_Y = 61, GRID_COLS = 14, GRID_ROWS = 8, CELL = 18;
    private static final int SCROLL_X = 269, SCROLL_Y = GRID_Y, SCROLL_W = 6, SCROLL_H = GRID_ROWS * CELL;

    private static final int TURN = UpgradeRules.FULL_TURN;
    private static final long FLASH_DURATION_NS = 1_600_000_000L;
    private static final EnumSet<Category> ENABLED_CATEGORIES = EnumSet.allOf(Category.class);
    private static final Comparator<Choice> BY_KEY = Comparator.comparing(Choice::key)
            .thenComparing(choice -> choice.variant.key(), Comparator.nullsFirst(Comparator.naturalOrder()))
            .thenComparingInt(choice -> choice.variant.level());

    private final UpgradeWheel wheel = new UpgradeWheel();
    private final List<Choice> catalog = new ArrayList<>();
    private final List<Choice> visible = new ArrayList<>();
    private final DepositButton[] shortcuts = new DepositButton[6];
    private final DepositButton[] filterButtons = new DepositButton[Category.values().length];
    private EditBox search;
    private DepositButton closePicker, minus, plus, roll;
    private PriceTable loaded;
    private Choice target;
    private ItemStack targetStack = ItemStack.EMPTY;
    private int count = 1, scrollRow, displayedChance = -1, lastRevision = -1;
    private int lastSoundRevision = -1, lastTickBucket = -1;
    private String query = "", chanceText = "0.00%";
    private boolean picking, scrollingBar, draggingCount, spinning;
    private double angle, spinStart, spinDistance;
    private long spinStartNs, spinDurationNs, resultFlashUntil;
    private int resultFlashState;

    public UpgraderScreen(UpgraderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        search = new EditBox(font, leftPos + PICKER_X + 6, topPos + PICKER_Y + 6, PICKER_W - 30, 16, tr("upgrader.search"));
        search.setHint(tr("upgrader.search"));
        search.setMaxLength(80);
        search.setValue(query);
        search.setResponder(value -> {
            query = value;
            scrollRow = 0;
            filter();
        });
        addRenderableWidget(search);

        closePicker = styledButton(Component.literal("×"), PICKER_X + PICKER_W - 21, PICKER_Y + 6, 16, 16,
                DepositButton.Style.NEUTRAL, clicked -> {
                    playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.0f);
                    setPicking(false);
                });
        closePicker.setTooltip(Tooltip.create(tr("upgrader.close_picker")));

        Category[] categories = Category.values();
        for (int i = 0; i < categories.length; i++) {
            Category category = categories[i];
            filterButtons[i] = styledButton(tr("upgrader.filter." + category.key),
                    PICKER_X + 6 + i * FILTER_STEP, FILTER_Y, FILTER_W, FILTER_H,
                    DepositButton.Style.PRIMARY_GREEN, clicked -> toggleCategory(category));
        }
        syncFilterButtons();

        minus = styledButton(Component.literal("−"), TARGET_CARD + 8, AMOUNT_Y, 14, AMOUNT_H,
                DepositButton.Style.NEUTRAL, clicked -> adjust(-1));
        plus = styledButton(Component.literal("+"), TARGET_CARD + CARD_W - 22, AMOUNT_Y, 14, AMOUNT_H,
                DepositButton.Style.NEUTRAL, clicked -> adjust(1));

        roll = styledButton(tr("upgrader.roll"), 8, ROW_Y, 118, ROW_H, DepositButton.Style.PRIMARY_GOLD, clicked -> start());

        int[] multipliers = {2, 4, 8};
        int[] chances = {30, 50, 70};
        for (int i = 0; i < 3; i++) {
            int multiplier = multipliers[i], chance = chances[i];
            shortcuts[i] = styledButton(Component.literal("×" + multiplier), 132 + i * 23, ROW_Y, 21, ROW_H,
                    DepositButton.Style.NEUTRAL, clicked -> shortcut(stakeCents() * multiplier, 1));
            shortcuts[i + 3] = styledButton(Component.literal(chance + "%"), 204 + i * 26, ROW_Y, 24, ROW_H,
                    DepositButton.Style.NEUTRAL, clicked -> shortcut(stakeCents() * 90, chance));
        }
        refresh();
    }

    @Override
    protected boolean hideContainerSlots() {
        return picking;
    }

    @Override
    protected void refresh() {
        var snapshot = ClientPrices.current();
        if (snapshot != loaded) rebuild(snapshot);
        if (search == null) return;
        boolean unlocked = unlocked();
        boolean hasStake = stakeCents() > 0;
        search.setVisible(picking);
        search.active = picking && unlocked;
        closePicker.visible = picking;
        closePicker.active = picking && unlocked;
        for (DepositButton btn : filterButtons) {
            if (btn == null) continue;
            btn.visible = picking;
            btn.active = picking && unlocked;
        }
        boolean showCount = !picking && target != null;
        minus.visible = plus.visible = showCount;
        minus.active = showCount && unlocked && count > 1;
        plus.active = showCount && unlocked && count < UpgradeTargets.maxCount(target.stack.getItem());
        roll.visible = !picking;
        roll.active = canRoll();
        boolean hasTargets = hasAllowedTargets();
        for (DepositButton shortcut : shortcuts) {
            shortcut.visible = !picking;
            shortcut.active = unlocked && hasStake && hasTargets;
        }
    }

    private void setPicking(boolean open) {
        if (open && (!unlocked() || loaded == null)) return;
        picking = open;
        scrollingBar = false;
        draggingCount = false;
        refresh();
        if (open) {
            setFocused(search);
        } else if (getFocused() == search || getFocused() == closePicker) {
            setFocused(null);
        }
    }

    private void rebuild(PriceTable snapshot) {
        loaded = snapshot;
        catalog.clear();
        if (snapshot != null && minecraft != null && minecraft.level != null) {
            var level = minecraft.level;
            var registry = BuiltInRegistries.ITEM;
            for (Item item : registry) {
                if (!snapshot.eligible(item)) continue;
                ResourceLocation key = registry.getKey(item);
                UpgradeTargets.variants(item, level.registryAccess(), level.enabledFeatures()).forEach(variant -> {
                    ItemStack stack = UpgradeTargets.create(item, 1, variant.rawId(), variant.level(),
                            level.registryAccess(), level.enabledFeatures());
                    if (stack.isEmpty()) return;
                    Component name = targetName(stack, variant);
                    String terms = (name.getString() + " " + key + (variant.key() == null ? "" : " " + variant.key())).toLowerCase(Locale.ROOT);
                    catalog.add(new Choice(key, variant, stack, name, snapshot.stackCents(stack), terms, classify(stack)));
                });
            }
            catalog.sort(Comparator.comparingLong(Choice::cents).thenComparing(BY_KEY));
        }
        select(null);
        scrollRow = 0;
        filter();
    }

    private static Component targetName(ItemStack stack, UpgradeTargets.Variant variant) {
        Component name = stack.getHoverName();
        if (stack.is(Items.ENCHANTED_BOOK)) {
            Enchantment ench = BuiltInRegistries.ENCHANTMENT.byId(variant.rawId());
            if (ench != null) {
                return tr("upgrader.enchanted", name, ench.getFullname(variant.level()));
            }
        }
        if (variant.key() != null && "minecraft".equals(variant.key().getNamespace())) {
            String path = variant.key().getPath();
            if (path.startsWith("long_")) return tr("upgrader.extended", name);
            if (path.startsWith("strong_")) return tr("upgrader.strong", name);
        }
        return name;
    }

    private void filter() {
        String term = query.strip().toLowerCase(Locale.ROOT);
        visible.clear();
        for (Choice choice : catalog) {
            if (ENABLED_CATEGORIES.contains(choice.category) && choice.terms.contains(term)) {
                visible.add(choice);
            }
        }
        scrollRow = Math.min(scrollRow, maxScrollRow());
    }

    private void toggleCategory(Category category) {
        if (!unlocked()) return;
        boolean enabled;
        if (ENABLED_CATEGORIES.contains(category)) {
            ENABLED_CATEGORIES.remove(category);
            enabled = false;
        } else {
            ENABLED_CATEGORIES.add(category);
            enabled = true;
        }
        syncFilterButtons();
        scrollRow = 0;
        filter();
        refresh();
        playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, enabled ? 1.15f : 0.85f);
    }

    private void soloCategory(Category category) {
        if (!unlocked()) return;
        if (ENABLED_CATEGORIES.size() == 1 && ENABLED_CATEGORIES.contains(category)) {
            ENABLED_CATEGORIES.addAll(EnumSet.allOf(Category.class));
        } else {
            ENABLED_CATEGORIES.clear();
            ENABLED_CATEGORIES.add(category);
        }
        syncFilterButtons();
        scrollRow = 0;
        filter();
        refresh();
        playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.25f);
    }

    private void syncFilterButtons() {
        Category[] categories = Category.values();
        for (int i = 0; i < categories.length; i++) {
            DepositButton btn = filterButtons[i];
            if (btn == null) continue;
            Category cat = categories[i];
            boolean on = ENABLED_CATEGORIES.contains(cat);
            btn.setStyle(on ? DepositButton.Style.PRIMARY_GREEN : DepositButton.Style.TOGGLE_OFF);
            Component fullName = tr("upgrader.filter." + cat.key + ".full");
            btn.setTooltip(Tooltip.create(tr(on ? "upgrader.filter.tooltip_on" : "upgrader.filter.tooltip_off", fullName)));
        }
    }

    private boolean hasAllowedTargets() {
        for (Choice choice : catalog) {
            if (ENABLED_CATEGORIES.contains(choice.category)) return true;
        }
        return false;
    }

    private static Category classify(ItemStack stack) {
        Item item = stack.getItem();
        if (item == Items.ENCHANTED_BOOK) return Category.BOOKS;
        if (item instanceof PotionItem) return Category.POTIONS;
        if (item instanceof BlockItem) return Category.BLOCKS;
        if (stack.isDamageableItem() || item instanceof ArmorItem || item instanceof TieredItem
                || item instanceof ProjectileWeaponItem || item instanceof TridentItem
                || item instanceof ShieldItem || item instanceof ElytraItem) {
            return Category.GEAR;
        }
        return Category.RESOURCES;
    }

    private void select(Choice choice) {
        target = choice;
        count = 1;
        targetStack = choice == null ? ItemStack.EMPTY : choice.stack;
    }

    private void adjust(int delta) {
        if (!unlocked() || target == null) return;
        int next = Mth.clamp(count + delta, 1, UpgradeTargets.maxCount(target.stack.getItem()));
        if (next != count) {
            count = next;
            targetStack = count == 1 ? target.stack : target.stack.copyWithCount(count);
            playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, delta > 0 ? 1.2f : 1.05f);
        }
    }

    private void shortcut(long numerator, int denominator) {
        if (!unlocked() || stakeCents() == 0) return;
        Choice best = null;
        long distance = Long.MAX_VALUE;
        for (Choice choice : catalog) {
            if (!ENABLED_CATEGORIES.contains(choice.category)) continue;
            long candidate = Math.abs(choice.cents * denominator - numerator);
            if (candidate < distance || candidate == distance && BY_KEY.compare(choice, best) < 0) {
                best = choice;
                distance = candidate;
            }
        }
        if (best == null) return;
        select(best);
        search.setValue("");
        int idx = visible.indexOf(best);
        scrollRow = idx < 0 ? 0 : Math.min(idx / GRID_COLS, maxScrollRow());
        setPicking(false);
        playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.15f);
    }

    private boolean unlocked() {
        return menu.state().phase().stakeUnlocked() && !waiting();
    }

    private long stakeCents() {
        return loaded == null ? 0 : loaded.stackCents(menu.stake());
    }

    private boolean canRoll() {
        return unlocked() && !picking && stakeCents() > 0 && target != null && spinProgress() >= 1.0;
    }

    private double spinProgress() {
        if (!spinning || spinDurationNs <= 0) return 1.0;
        return Mth.clamp((System.nanoTime() - spinStartNs) / (double) spinDurationNs, 0.0, 1.0);
    }

    private void start() {
        if (canRoll() && send(CasinoAction.UPGRADE, true, Item.getId(target.stack.getItem()), count,
                target.variant.rawId(), target.variant.level())) {
            setPicking(false);
            lastTickBucket = -1;
            playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.0f);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component heading = tr("upgrader.title");
        int titleW = font.width(heading);
        UiArt.headerDivider(graphics, 12, imageWidth - 12, 9, CENTER - titleW / 2 - 4, CENTER + titleW / 2 + 4);
        graphics.drawString(font, heading, CENTER - titleW / 2, 6, TEXT, false);
        if (!picking) {
            graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
        }
    }

    @Override
    protected void drawGame(GuiGraphics graphics, int mouseX, int mouseY) {
        if (picking) {
            drawPicker(graphics, mouseX, mouseY);
            return;
        }
        var state = menu.state();
        Phase phase = state.phase();
        ItemStack stakeStack = menu.stake();
        long stake = stakeCents();

        if (state.revision() != lastRevision) {
            lastRevision = state.revision();
            if (phase == Phase.ANIMATING) {
                resultFlashState = 0;
                double startMod = ((angle % TURN) + TURN) % TURN;
                double targetAngle = state.detail() >= 0 ? state.detail() : 0;
                double delta = ((targetAngle - startMod) % TURN + TURN) % TURN;
                spinStart = startMod;
                spinDistance = TURN * 4.0 + delta;
                spinStartNs = menu.receivedAt();
                spinDurationNs = Math.max(1L, state.animationTicks() * 50_000_000L);
                spinning = true;
                lastTickBucket = (int) Math.floor(spinStart / (TURN / 30.0));
            }
        }

        double progress = spinProgress();
        if (spinning) {
            double eased = 1.0 - Math.pow(1.0 - progress, 3.2);
            angle = spinStart + spinDistance * eased;
            emitWheelTick(angle);
            if (progress >= 1.0 && phase != Phase.ANIMATING) {
                spinning = false;
                if (state.detail() >= 0) angle = state.detail();
            }
        } else {
            angle = state.detail() >= 0 && (phase == Phase.WON || phase == Phase.LOST) ? state.detail() : 0;
        }

        boolean showRolledChance = phase == Phase.ANIMATING || spinning || (state.detail() >= 0 && stake == 0);
        int chance = showRolledChance ? state.gameValue()
                : stake > 0 && target != null ? UpgradeRules.chanceBps(stake, target.cents * count) : 0;
        if (chance != displayedChance) {
            displayedChance = chance;
            chanceText = String.format(Locale.forLanguageTag(minecraft.getLanguageManager().getSelected().replace('_', '-')),
                    "%.2f%%", chance / 100.0);
        }

        if ((phase == Phase.WON || phase == Phase.LOST) && state.revision() != lastSoundRevision && !spinning) {
            lastSoundRevision = state.revision();
            resultFlashUntil = System.nanoTime() + FLASH_DURATION_NS;
            resultFlashState = phase == Phase.WON ? 1 : -1;
            if (phase == Phase.WON) {
                playSound(SoundEvents.ANVIL_USE, 0.55f, 1.25f);
                playSound(SoundEvents.PLAYER_LEVELUP, 0.5f, 1.45f);
            } else {
                playSound(SoundEvents.ANVIL_LAND, 0.6f, 0.7f);
            }
        }

        int flash = System.nanoTime() < resultFlashUntil ? resultFlashState : 0;

        // 1. Left Card (Stake) — clean light-gray recessed card
        UiArt.recessedCard(graphics, leftPos + STAKE_CARD, topPos + CARD_TOP, CARD_W, CARD_H, 0);
        UiArt.slot(graphics, leftPos + STAKE_SLOT_X - 1, topPos + STAKE_SLOT_Y - 1);
        centered(graphics, tr("stake"), STAKE_CARD + CARD_W / 2, CARD_TOP + 4, UiArt.TEXT_MUTED);
        if (stakeStack.isEmpty()) {
            drawWrappedCentered(graphics, tr("upgrader.pick_input"), STAKE_CARD + 5, 62, CARD_W - 10, TEXT);
            drawWrappedCentered(graphics, tr("upgrader.pick_input_hint"), STAKE_CARD + 5, 84, CARD_W - 10, UiArt.TEXT_MUTED);
        } else {
            cardLine(graphics, STAKE_CARD, stakeStack.getHoverName(), 62, TEXT);
            drawValue(graphics, STAKE_CARD, loaded == null ? "—" : price(stakeCents()), 75);
        }

        // 2. Right Card (Target) — clean light-gray recessed card
        boolean hoverBar = inCountBar(mouseX, mouseY) && unlocked() && target != null
                && UpgradeTargets.maxCount(target.stack.getItem()) > 1;
        boolean hoverTarget = inTargetCard(mouseX, mouseY) && !hoverBar && !draggingCount && unlocked() && loaded != null;
        UiArt.recessedCard(graphics, leftPos + TARGET_CARD, topPos + CARD_TOP, CARD_W, CARD_H,
                hoverTarget ? 0x60ffffff : 0);
        UiArt.slot(graphics, leftPos + TARGET_SLOT_X - 1, topPos + TARGET_SLOT_Y - 1);
        centered(graphics, tr("upgrader.target"), TARGET_CARD + CARD_W / 2, CARD_TOP + 4, UiArt.TEXT_MUTED);
        if (target != null) {
            graphics.renderItem(targetStack, leftPos + TARGET_SLOT_X, topPos + TARGET_SLOT_Y);
            cardLine(graphics, TARGET_CARD, target.name, 60, TEXT);
            drawValue(graphics, TARGET_CARD, price(target.cents * count), 70);
            centered(graphics, Component.literal("×" + count), TARGET_CARD + CARD_W / 2, AMOUNT_Y + 2, TEXT);
            int max = UpgradeTargets.maxCount(target.stack.getItem());
            float countRatio = max <= 1 ? 1f : (float) (count - 1) / (max - 1);
            float barFill = max <= 1 ? 1f : (float) count / max;
            int bx = leftPos + BAR_X, by = topPos + BAR_Y;
            UiArt.meterBar(graphics, bx, by, BAR_W, BAR_H, barFill,
                    (hoverBar || draggingCount) ? 0xff46b86a : 0xff3da65e,
                    (hoverBar || draggingCount) ? 0xff98f2b4 : 0xff7ae098);
            if (max > 1) {
                int thumbX = bx + 1 + Math.round(countRatio * (BAR_W - 5));
                int thumbColor = (hoverBar || draggingCount) ? 0xffffffff : 0xffdcdcdc;
                graphics.fill(thumbX - 1, by - 2, thumbX + 4, by + BAR_H + 2, 0xff363636);
                graphics.fill(thumbX, by - 1, thumbX + 3, by + BAR_H + 1, thumbColor);
            }
        } else {
            int cx = leftPos + TARGET_SLOT_X + 8, cy = topPos + TARGET_SLOT_Y + 8;
            int plusColor = hoverTarget ? 0xffffffff : 0xffb8b8b8;
            graphics.fill(cx - 4, cy - 1, cx + 4, cy + 1, plusColor);
            graphics.fill(cx - 1, cy - 4, cx + 1, cy + 4, plusColor);
            drawWrappedCentered(graphics, tr("upgrader.pick_target"), TARGET_CARD + 5, 62, CARD_W - 10, TEXT);
            drawWrappedCentered(graphics, tr("upgrader.pick_target_hint"), TARGET_CARD + 5, 84, CARD_W - 10, UiArt.TEXT_MUTED);
        }

        // 3. Center Wheel
        wheel.draw(graphics, leftPos + CENTER, topPos + WHEEL_Y, chance, angle, flash);
        int chanceColor = flash > 0 ? UiArt.TEXT_WIN : flash < 0 ? UiArt.TEXT_LOSS : 0xff222222;
        centered(graphics, Component.literal(chanceText), CENTER, WHEEL_Y - 8, chanceColor);
        Component wheelSub = state.error() != Error.NONE ? tr("upgrader.lost_tag")
                : loaded == null ? tr("price.loading")
                : (phase == Phase.ANIMATING || spinning) ? tr("upgrader.spinning")
                : flash > 0 ? tr("upgrader.won_tag")
                : flash < 0 ? tr("upgrader.lost_tag")
                : tr("upgrader.chance");
        int subColor = state.error() != Error.NONE ? UiArt.TEXT_LOSS
                : flash > 0 ? UiArt.TEXT_WIN : flash < 0 ? UiArt.TEXT_LOSS : UiArt.TEXT_MUTED;
        centered(graphics, wheelSub, CENTER, WHEEL_Y + 4, subColor);
    }

    private void emitWheelTick(double currentAngle) {
        int bucket = (int) Math.floor(currentAngle / (TURN / 30.0));
        if (bucket != lastTickBucket) {
            lastTickBucket = bucket;
            playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 0.28f, 1.65f);
        }
    }

    private void drawPicker(GuiGraphics graphics, int mouseX, int mouseY) {
        int px = leftPos + PICKER_X, py = topPos + PICKER_Y;
        UiArt.recessedCard(graphics, px, py, PICKER_W, PICKER_H, 0);

        int gx = leftPos + GRID_X, gy = topPos + GRID_Y;
        int totalRows = totalRows();
        if (visible.isEmpty()) {
            centered(graphics, tr(loaded == null ? "price.loading" : "upgrader.no_targets"),
                    PICKER_X + PICKER_W / 2, GRID_Y + 68, UiArt.TEXT_MUTED);
        } else {
            for (int r = 0; r < GRID_ROWS; r++) {
                for (int c = 0; c < GRID_COLS; c++) {
                    int idx = (scrollRow + r) * GRID_COLS + c;
                    int sx = gx + c * CELL;
                    int sy = gy + r * CELL;
                    UiArt.slot(graphics, sx, sy);
                    if (idx >= visible.size()) continue;
                    Choice choice = visible.get(idx);
                    boolean hover = mouseX >= sx && mouseX < sx + CELL && mouseY >= sy && mouseY < sy + CELL;
                    if (choice == target) {
                        graphics.fill(sx + 1, sy + 1, sx + CELL - 1, sy + CELL - 1, 0x99f2c84b);
                        graphics.renderOutline(sx, sy, CELL, CELL, 0xffd4961a);
                    } else if (hover) {
                        graphics.fill(sx + 1, sy + 1, sx + CELL - 1, sy + CELL - 1, 0x80ffffff);
                    }
                    graphics.renderItem(choice.stack, sx + 1, sy + 1);
                }
            }
        }
        UiArt.scrollbar(graphics, leftPos + SCROLL_X, topPos + SCROLL_Y, SCROLL_W, SCROLL_H, scrollRow, maxScrollRow());

        int shownRow = totalRows == 0 ? 0 : scrollRow + 1;
        label(graphics, tr("upgrader.picker_footer", visible.size(), shownRow, Math.max(1, totalRows)),
                PICKER_X + 6, PICKER_Y + PICKER_H - 13, UiArt.TEXT_MUTED);
        Component escHint = tr("upgrader.esc_close");
        label(graphics, escHint, PICKER_X + PICKER_W - 6 - font.width(escHint), PICKER_Y + PICKER_H - 13, UiArt.TEXT_MUTED);
    }

    private void drawWrappedCentered(GuiGraphics graphics, Component text, int relX, int relY, int maxWidth, int color) {
        var lines = font.split(text, maxWidth);
        int cx = leftPos + relX + maxWidth / 2;
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            var line = lines.get(i);
            graphics.drawString(font, line, cx - font.width(line) / 2, topPos + relY + i * 9, color, false);
        }
    }

    private void cardLine(GuiGraphics graphics, int cardX, Component text, int y, int color) {
        if (font.width(text) <= CARD_W - 8) centered(graphics, text, cardX + CARD_W / 2, y, color);
        else clipped(graphics, text, cardX + 4, y, CARD_W - 8, color);
    }

    private void drawValue(GuiGraphics graphics, int cardX, String amount, int y) {
        Component value = tr("upgrader.value", amount);
        if (font.width(value) > CARD_W - 8) value = Component.literal(amount);
        cardLine(graphics, cardX, value, y, UiArt.TEXT_GOLD);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!picking) {
            super.renderTooltip(graphics, mouseX, mouseY);
        }
        ItemStack hovered = ItemStack.EMPTY;
        if (picking) {
            int idx = pickerIndexAt(mouseX, mouseY);
            if (idx >= 0 && idx < visible.size()) hovered = visible.get(idx).stack;
        } else if (target != null && mouseX >= leftPos + TARGET_SLOT_X && mouseX < leftPos + TARGET_SLOT_X + 16
                && mouseY >= topPos + TARGET_SLOT_Y && mouseY < topPos + TARGET_SLOT_Y + 16) {
            hovered = targetStack;
        }
        if (!hovered.isEmpty()) {
            graphics.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    private int pickerIndexAt(double mouseX, double mouseY) {
        if (!picking) return -1;
        int rx = (int) Math.floor(mouseX - (leftPos + GRID_X));
        int ry = (int) Math.floor(mouseY - (topPos + GRID_Y));
        if (rx < 0 || ry < 0 || rx >= GRID_COLS * CELL || ry >= GRID_ROWS * CELL) return -1;
        int col = rx / CELL;
        int row = ry / CELL;
        int idx = (scrollRow + row) * GRID_COLS + col;
        return idx < visible.size() ? idx : -1;
    }

    private static boolean inButtonBounds(DepositButton btn, double x, double y) {
        return x >= btn.getX() && x < btn.getX() + btn.getWidth()
                && y >= btn.getY() && y < btn.getY() + btn.getHeight();
    }

    private boolean inTargetCard(double x, double y) {
        return !picking && x >= leftPos + TARGET_CARD && x < leftPos + TARGET_CARD + CARD_W
                && y >= topPos + CARD_TOP && y < topPos + CARD_BOTTOM;
    }

    private boolean inCountBar(double x, double y) {
        return !picking && target != null
                && x >= leftPos + BAR_X - 2 && x <= leftPos + BAR_X + BAR_W + 2
                && y >= topPos + BAR_Y - 3 && y <= topPos + BAR_Y + BAR_H + 3;
    }

    private void updateCountFromMouse(double mouseX, boolean playClick) {
        if (!unlocked() || target == null) return;
        int max = UpgradeTargets.maxCount(target.stack.getItem());
        if (max <= 1) return;
        float ratio = Mth.clamp((float) ((mouseX - (leftPos + BAR_X + 1)) / Math.max(1.0, BAR_W - 2)), 0f, 1f);
        int next = Mth.clamp(1 + Math.round(ratio * (max - 1)), 1, max);
        if (next != count) {
            count = next;
            targetStack = count == 1 ? target.stack : target.stack.copyWithCount(count);
            if (playClick) {
                playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.0f + 0.25f * ratio);
            }
        }
    }

    private boolean inScrollbar(double x, double y) {
        return picking && x >= leftPos + SCROLL_X - 1 && x <= leftPos + SCROLL_X + SCROLL_W + 1
                && y >= topPos + SCROLL_Y && y < topPos + SCROLL_Y + SCROLL_H;
    }

    private int totalRows() {
        return (visible.size() + GRID_COLS - 1) / GRID_COLS;
    }

    private int maxScrollRow() {
        return Math.max(0, totalRows() - GRID_ROWS);
    }

    private void updateScrollFromMouse(double mouseY) {
        int max = maxScrollRow();
        if (max <= 0) {
            scrollRow = 0;
            return;
        }
        float ratio = (float) (mouseY - (topPos + SCROLL_Y)) / Math.max(1, SCROLL_H);
        scrollRow = Mth.clamp(Math.round(ratio * max), 0, max);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        refresh();
        if (picking) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                if (closePicker.mouseClicked(mouseX, mouseY, button)) return true;
                for (DepositButton btn : filterButtons) {
                    if (btn != null && btn.mouseClicked(mouseX, mouseY, button)) return true;
                }
                if (search.mouseClicked(mouseX, mouseY, button)) {
                    setFocused(search);
                    return true;
                }
                if (inScrollbar(mouseX, mouseY)) {
                    scrollingBar = true;
                    updateScrollFromMouse(mouseY);
                    return true;
                }
                int idx = pickerIndexAt(mouseX, mouseY);
                if (idx >= 0 && unlocked()) {
                    select(visible.get(idx));
                    playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.1f);
                    setPicking(false);
                    return true;
                }
            } else if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                Category[] categories = Category.values();
                for (int i = 0; i < filterButtons.length; i++) {
                    DepositButton btn = filterButtons[i];
                    if (btn != null && btn.visible && btn.active && inButtonBounds(btn, mouseX, mouseY)) {
                        soloCategory(categories[i]);
                        return true;
                    }
                }
            }
            return true;
        }
        if (button == InputConstants.MOUSE_BUTTON_LEFT && inTargetCard(mouseX, mouseY) && unlocked() && loaded != null) {
            if (minus.visible && (inButtonBounds(minus, mouseX, mouseY) || inButtonBounds(plus, mouseX, mouseY))) {
                return super.mouseClicked(mouseX, mouseY, button);
            }
            if (inCountBar(mouseX, mouseY)) {
                draggingCount = true;
                updateCountFromMouse(mouseX, true);
                return true;
            }
            playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.0f);
            setPicking(true);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (picking && scrollingBar) {
            updateScrollFromMouse(mouseY);
            return true;
        }
        if (!picking && draggingCount) {
            updateCountFromMouse(mouseX, false);
            return true;
        }
        return !picking && super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        scrollingBar = false;
        draggingCount = false;
        return !picking && super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dy) {
        if (picking) {
            if (unlocked() && dy != 0) {
                scrollRow = Mth.clamp(scrollRow - (int) Math.copySign(Math.ceil(Math.abs(dy)), dy), 0, maxScrollRow());
            }
            return true;
        }
        if (unlocked() && dy != 0 && inCountBar(x, y)) {
            adjust(dy > 0 ? 1 : -1);
            return true;
        }
        return super.mouseScrolled(x, y, dy);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (picking) {
            if (keyCode == InputConstants.KEY_ESCAPE) {
                playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.4f, 0.95f);
                setPicking(false);
                return true;
            }
            if (search.isFocused()) {
                if (search.keyPressed(keyCode, scanCode, modifiers)) return true;
                if (minecraft != null && minecraft.options.keyInventory.matches(keyCode, scanCode)) return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private enum Category {
        RESOURCES("resources"),
        GEAR("gear"),
        BLOCKS("blocks"),
        BOOKS("books"),
        POTIONS("potions");

        final String key;

        Category(String key) {
            this.key = key;
        }
    }

    private record Choice(ResourceLocation key, UpgradeTargets.Variant variant, ItemStack stack, Component name,
                          long cents, String terms, Category category) {}
}
