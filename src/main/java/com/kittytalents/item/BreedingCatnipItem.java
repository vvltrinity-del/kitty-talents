package com.kittytalents.item;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BreedingCatnipItem extends Item {
    public BreedingCatnipItem(Properties properties) {
        super(properties.rarity(Rarity.UNCOMMON));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof TalentedCat cat && com.kittytalents.core.perm.CatPermissions.can(player, cat, com.kittytalents.core.perm.CatAction.CARE)) {
            if (cat.isExpecting()) {
                if (!player.level().isClientSide()) {
                    player.sendOverlayMessage(Component.translatable("message.kittytalents.already_expecting", cat.getName(),
                            com.kittytalents.util.TimeText.clock(cat.getKittenSeconds())));
                }
                return InteractionResult.SUCCESS;
            }
            if (!cat.isInLove() && cat.getAge() == 0) {
                if (!player.level().isClientSide()) {
                    cat.setInLove(player);
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    cat.playSound(com.kittytalents.util.CatSounds.purr(), 1.0F, 1.0F);

                    if (cat.level() instanceof ServerLevel serverLevel) {
                        for (int i = 0; i < 7; i++) {
                            serverLevel.sendParticles(ParticleTypes.HEART,
                                    cat.getX() + (serverLevel.getRandom().nextDouble() - 0.5D),
                                    cat.getY() + 0.5D + (serverLevel.getRandom().nextDouble() - 0.5D),
                                    cat.getZ() + (serverLevel.getRandom().nextDouble() - 0.5D),
                                    1, 0, 0, 0, 0);
                        }
                    }
                    player.sendOverlayMessage(Component.literal(cat.getName().getString() + " is ready for breeding!").withStyle(ChatFormatting.LIGHT_PURPLE));
                }
                return InteractionResult.SUCCESS;
            }
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipOut, TooltipFlag flag) {
        Level level = context.level();
        List<Component> tooltip = new com.kittytalents.util.TooltipList(tooltipOut);
        tooltip.add(Component.literal("Potent feline breeding catnip.").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Feed two compatible Talented Cats to produce a talented kitten.").withStyle(ChatFormatting.GRAY));
    }
}
