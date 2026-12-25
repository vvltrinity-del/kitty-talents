package com.kittytalents.block;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

import com.kittytalents.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class KittenIncubatorBlock extends BaseEntityBlock {
    public static final com.mojang.serialization.MapCodec<KittenIncubatorBlock> CODEC = simpleCodec(KittenIncubatorBlock::new);

    @Override
    protected com.mojang.serialization.MapCodec<KittenIncubatorBlock> codec() {
        return CODEC;
    }

    /** Front of the model; rotated by the blockstate (4.0 Phase 2: 3D models). Blocks placed in 3.0 load as NORTH. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final java.util.Map<Direction, VoxelShape> SHAPES = KTShapes.byFacing(KTShapes.of(new double[]{2, 0, 3, 14, 5, 13}, new double[]{2.4, 5, 7.5, 13.6, 13, 8.5}));

    public KittenIncubatorBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KittenIncubatorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.KITTEN_INCUBATOR.get(), KittenIncubatorBlockEntity::tick);
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return com.kittytalents.util.BlockUse.of(use(state, level, pos, player, hand, hit));
    }

    /** Any right-click, empty hand included. */
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (level.getBlockEntity(pos) instanceof KittenIncubatorBlockEntity incubator) {
            // Extract output from slot 2
            ItemStack output = incubator.getInventory().getStackInSlot(2);
            if (!output.isEmpty() && held.isEmpty()) {
                if (!level.isClientSide) {
                    ItemStack taken = output.copy();
                    if (!player.addItem(taken)) player.drop(taken, false); // full inventory (the empty hand can be the off hand)
                    incubator.getInventory().setStackInSlot(2, ItemStack.EMPTY);
                    level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 1.2F);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }

            var inv = incubator.getInventory();
            // An empty hand asks how long it takes; sneaking (or when nothing is growing) it takes an ingredient back
            if (held.isEmpty() && incubator.isWorking() && !player.isSecondaryUseActive()) {
                if (!level.isClientSide) {
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal("Kitten ready in "
                            + com.kittytalents.util.TimeText.clock(incubator.secondsLeft()) + ". Sneak to take the food and catnip back."), true);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (held.isEmpty()) {
                int slot = !inv.getStackInSlot(1).isEmpty() ? 1 : 0;
                if (inv.getStackInSlot(slot).isEmpty()) return InteractionResult.PASS;
                if (!level.isClientSide) {
                    ItemStack taken = inv.getStackInSlot(slot).copy();
                    inv.setStackInSlot(slot, ItemStack.EMPTY);
                    if (!player.addItem(taken)) player.drop(taken, false);
                    level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 1.2F);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            // Cat food goes in the first slot, catnip in the second
            int slot = KittenIncubatorBlockEntity.isCatnip(held) ? 1 : KittenIncubatorBlockEntity.isFood(held) ? 0 : -1;
            if (slot >= 0 && inv.getStackInSlot(slot).isEmpty()) {
                if (!level.isClientSide) {
                    inv.setStackInSlot(slot, held.split(1));
                    level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1.0F);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (slot < 0 && !(held.getItem() instanceof net.minecraft.world.item.BlockItem)) {
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("The Incubator needs cat food and catnip."), true);
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof KittenIncubatorBlockEntity incubator) {
                incubator.dropContents();
            }
            super.onRemove(state, level, pos, newState, isMoving);
        }
    }
}
