package me.haydenb.assemblylinemachines.block.helpers;

import java.util.ArrayList;

import com.mojang.datafixers.util.Pair;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class BasicTileEntity extends BlockEntity{


	public BasicTileEntity(BlockEntityType<?> pType, BlockPos pLevelPosition, BlockState pBlockState) {
		super(pType, pLevelPosition, pBlockState);
	}

	//Synchronizes data on block update between client and server.
	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider lookupProvider) {
		super.onDataPacket(net, pkt, lookupProvider);
		handleUpdateTag(pkt.getTag(), lookupProvider);
	}

	//Synchronizes data on world load between client and server.
	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider lookupProvider) {
		CompoundTag tag = super.getUpdateTag(lookupProvider);
		this.saveAdditional(tag, lookupProvider);
		return tag;
	}

	@Override
	public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider lookupProvider) {
		if(tag == null) tag = new CompoundTag();
		this.loadAdditional(tag, lookupProvider);
	}

	@Override
	protected void saveAdditional(CompoundTag compound, HolderLookup.Provider pProvider) {
		super.saveAdditional(compound, pProvider);
	}

	@Override
	protected void loadAdditional(CompoundTag compound, HolderLookup.Provider pProvider) {
		super.loadAdditional(compound, pProvider);
	}

	public void sendUpdates() {
		this.getLevel().setBlocksDirty(this.getBlockPos(), getBlockState(), getBlockState());
		this.getLevel().sendBlockUpdated(this.getBlockPos(), getBlockState(), getBlockState(), 2);
		this.setChanged();
	}

	public boolean supportsTOP() {
		return false;
	}

	public ArrayList<Pair<String, Object>> getTOPObjectList(){
		return null;
	}

}
