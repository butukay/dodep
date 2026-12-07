package io.github.butukay.deposit.menu;

import io.github.butukay.deposit.DepositMod;
import io.github.butukay.deposit.chicken.ChickenMenu;
import io.github.butukay.deposit.price.ServerPrices;
import io.github.butukay.deposit.upgrader.UpgraderMenu;
import java.security.SecureRandom;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntUnaryOperator;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class CasinoMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, DepositMod.MOD_ID);

    public static final RegistryObject<MenuType<UpgraderMenu>> UPGRADER = MENUS.register("upgrader",
            () -> IForgeMenuType.create((id, inv, buf) -> new UpgraderMenu(id, inv, OpenData.read(buf), null)));

    public static final RegistryObject<MenuType<ChickenMenu>> CHICKEN = MENUS.register("chicken",
            () -> IForgeMenuType.create((id, inv, buf) -> new ChickenMenu(id, inv, OpenData.read(buf), null)));

    private static final AtomicLong SESSION_IDS = new AtomicLong();
    private static final Map<MinecraftServer, SecureRandom> RANDOM = new IdentityHashMap<>();

    private CasinoMenus() {}

    public static void registerEvents() {
        ServerPrices.register(CasinoMenus::close);
        MinecraftForge.EVENT_BUS.addListener((ServerStartingEvent e) -> RANDOM.put(e.getServer(), new SecureRandom()));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> {
            var players = e.getServer().getPlayerList();
            if (players != null) players.getPlayers().forEach(CasinoMenus::close);
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> RANDOM.remove(e.getServer()));
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) closeBeforeSave(sp);
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase != TickEvent.Phase.END) return;
            for (ServerPlayer player : e.getServer().getPlayerList().getPlayers()) {
                if (player.containerMenu instanceof CasinoMenu menu) menu.tick(player);
            }
        });
    }

    public static boolean open(ServerPlayer player, String name, ServerFactory factory) {
        SecureRandom random = RANDOM.computeIfAbsent(player.server, s -> new SecureRandom());
        OpenData data = nextSession();
        NetworkHooks.openScreen(player, new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.translatable("item.deposit." + name);
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player ignored) {
                return factory.create(id, inventory, data, random::nextInt);
            }
        }, data::write);
        if (player.containerMenu instanceof CasinoMenu menu) {
            menu.sendState(player);
            return true;
        }
        return false;
    }

    public static OpenData nextSession() {
        return new OpenData(SESSION_IDS.incrementAndGet());
    }

    private static void close(ServerPlayer player) {
        if (player.containerMenu instanceof CasinoMenu) player.closeContainer();
    }

    public static void closeBeforeSave(ServerPlayer player) {
        if (player.containerMenu instanceof CasinoMenu) player.doCloseContainer();
    }

    @FunctionalInterface
    public interface ServerFactory {
        CasinoMenu create(int id, Inventory inventory, OpenData data, IntUnaryOperator nextInt);
    }
}
