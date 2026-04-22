/*
 * This file is part of the Meteor Client distribution
 * (https://github.com/MeteorDevelopment/meteor-client). Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.player;

import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_MIDDLE;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.meteor.MouseButtonEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.friends.Friend;
import meteordevelopment.meteorclient.systems.friends.Friend.FriendType;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.movement.VanillaFakeFly;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

public class MiddleClickExtra extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Mode> mode = sgGeneral.add(new EnumSetting.Builder<Mode>().name("mode")
            .description("Which item to use when you middle click.").defaultValue(Mode.Pearl)
            .build());

    private final Setting<Boolean> message = sgGeneral.add(new BoolSetting.Builder().name("message")
            .description("Sends a message to the player when you add them as a friend.")
            .defaultValue(false).visible(() -> mode.get() == Mode.AddFriend).build());

    private final Setting<Boolean> rocketInAir = sgGeneral.add(new BoolSetting.Builder().name("firework-while-flying")
            .description("Uses a rocket when flying.").defaultValue(true).build());

    public MiddleClickExtra() {
        super(Categories.Player, "middle-click-extra",
                "Perform various actions when you middle click.");
    }

    @EventHandler
    private void onMouseButton(MouseButtonEvent event) {
        if (event.action != KeyAction.Press || event.button != GLFW_MOUSE_BUTTON_MIDDLE
                || mc.currentScreen != null)
            return;

        VanillaFakeFly vanillaFakeFly = Modules.get().get(VanillaFakeFly.class);

        if (rocketInAir.get() && (mc.player.isFallFlying() || vanillaFakeFly.isFlying())) {
            if (vanillaFakeFly.isFlying()) {
                vanillaFakeFly.requestFirework();
            } else {
                if (MeteorClient.SWAP.beginSwap(Items.FIREWORK_ROCKET, true)) {
                    mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                    MeteorClient.SWAP.endSwap(true);
                } else {
                    warning("Unable to use the item.");
                }
            }

            event.cancel();
            return;
        }

        if (mode.get() == Mode.AddFriend) {
            if (mc.targetedEntity == null)
                return;
            if (!(mc.targetedEntity instanceof PlayerEntity player))
                return;

            if (!Friends.get().isFriend(player)) {
                Friends.get().add(new Friend(player, FriendType.Friend));
                info("Added %s to friends", player.getName().getString());
                if (message.get())
                    ChatUtils.sendPlayerMsg(
                            "/msg " + player.getName() + " I just friended you on Meteor.");
            } else {
                Friends.get().remove(Friends.get().get(player));
                info("Removed %s from friends", player.getName().getString());
            }
        }

        if (mode.get() == Mode.Pearl) {
            if (MeteorClient.SWAP.beginSwap(Items.ENDER_PEARL, true)) {
                mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                MeteorClient.SWAP.endSwap(true);
            } else {
                warning("Unable to use the item.");
            }
        }

        event.cancel();
    }

    public enum Mode {
        Pearl, Rocket,
        AddFriend
    }
}
