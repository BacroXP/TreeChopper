package com.chopper;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

import java.util.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TreeChopper implements ModInitializer {

	public static final String MOD_ID = "chopper";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		PlayerBlockBreakEvents.AFTER.register(this::chopTree);
	}

	private void chopTree(Level world, Player player, BlockPos pos,
						  BlockState state, BlockEntity blockEntity) {

		if (world.isClientSide()) return;
		if (!player.isCrouching()) return;
		if (!player.getMainHandItem().is(ItemTags.AXES)) return;
		if (!state.is(BlockTags.LOGS)) return;

		Block block = state.getBlock();
		ItemStack mainHand = player.getMainHandItem();
		Set<BlockPos> tree = getConnectedLogs(pos, block, world);

		if (calculateDurabilityCost(tree.size()) >= mainHand.getMaxDamage() - mainHand.getDamageValue()) return;

		for (BlockPos p: tree) {
			world.destroyBlock(p, true);
		}

		mainHand.setDamageValue(mainHand.getDamageValue() + calculateDurabilityCost(tree.size()) - 1);

		if (player instanceof ServerPlayer serverPlayer) {
			serverPlayer.awardStat(Stats.BLOCK_MINED.get(block), tree.size() - 1);
		}
	}

	private Set<BlockPos> getConnectedLogs(BlockPos pos, Block block, Level world) {
		Queue<BlockPos> queue = new LinkedList<>();
		Set<BlockPos> visited = new HashSet<>();
		queue.add(pos);
		visited.add(pos);

		while (!queue.isEmpty()) {
			BlockPos p = queue.poll();

			for (BlockPos offset : new BlockPos[]{
					p.north(), p.south(), p.east(), p.west(),
					p.above(), p.below(),
					p.above().north(), p.above().south(),
					p.above().east(), p.above().west()
			}) {
				if (!visited.contains(offset) && world.getBlockState(offset).is(block)) {
					visited.add(offset);
					queue.add(offset);
				}
			}
		}

		return visited;
	}

	private int calculateDurabilityCost(int logs) {
		return (int) (logs + Math.exp(0.03 * logs) - 1);
	}
}
