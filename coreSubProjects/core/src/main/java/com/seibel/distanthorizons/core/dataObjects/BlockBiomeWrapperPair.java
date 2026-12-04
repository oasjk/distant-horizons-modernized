package com.seibel.distanthorizons.core.dataObjects;

import com.seibel.distanthorizons.core.dataObjects.fullData.FullDataPointIdMap;
import com.seibel.distanthorizons.core.wrapperInterfaces.block.IBlockStateWrapper;
import com.seibel.distanthorizons.core.wrapperInterfaces.world.IBiomeWrapper;

import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * A pooled compound key between the biome and blockState. <br>
 * These objects are pooled since we will need this compound key
 * many times.
 * 
 * @see FullDataPointIdMap
 * @see IBlockStateWrapper
 * @see IBiomeWrapper
 */
public class BlockBiomeWrapperPair
{
	/** Fixed-size 2-way associative cache avoids nested ConcurrentHashMaps per BlockState and caps memory. */
	private static final int CACHE_SIZE = 1 << 16;
	private static final int CACHE_MASK = CACHE_SIZE - 1;
	private static final AtomicReferenceArray<BlockBiomeWrapperPair> CACHED_PAIRS = new AtomicReferenceArray<>(CACHE_SIZE);
	
	public final IBiomeWrapper biome;
	public final IBlockStateWrapper blockState;
	
	private int hashCode = 0;
	private boolean hashGenerated = false;
	private String serialString = null;
	
	
	
	//=============//
	// constructor //
	//=============//
	//region
	
	public static BlockBiomeWrapperPair get(IBlockStateWrapper blockState, IBiomeWrapper biome)
	{
		// nulls shouldn't happen, but just in case
		if (blockState == null)
		{
			throw new NullPointerException("Block state shouldn't be null.");
		}
		if (biome == null)
		{
			throw new NullPointerException("Biome wrapper shouldn't be null.");
		}
		
		
		int hash = generateHashCode(biome, blockState);
		int idx1 = hash & CACHE_MASK;
		int idx2 = (hash ^ (hash >>> 16)) & CACHE_MASK;
		
		BlockBiomeWrapperPair existing1 = CACHED_PAIRS.get(idx1);
		if (existing1 != null && matchesPair(existing1, blockState, biome))
		{
			return existing1;
		}
		if (idx2 != idx1)
		{
			BlockBiomeWrapperPair existing2 = CACHED_PAIRS.get(idx2);
			if (existing2 != null && matchesPair(existing2, blockState, biome))
			{
				return existing2;
			}
		}
		
		BlockBiomeWrapperPair created = new BlockBiomeWrapperPair(biome, blockState);
		created.hashCode = hash;
		created.hashGenerated = true;
		if (existing1 == null)
		{
			CACHED_PAIRS.lazySet(idx1, created);
		}
		else if (idx2 != idx1 && CACHED_PAIRS.get(idx2) == null)
		{
			CACHED_PAIRS.lazySet(idx2, created);
		}
		else
		{
			CACHED_PAIRS.lazySet(idx1, created);
		}
		return created;
	}
	private static boolean matchesPair(BlockBiomeWrapperPair pair, IBlockStateWrapper blockState, IBiomeWrapper biome)
	{
		return (pair.blockState == blockState || pair.blockState.getSerialString().equals(blockState.getSerialString()))
			&& (pair.biome == biome || pair.biome.getSerialString().equals(biome.getSerialString()));
	}
	private BlockBiomeWrapperPair(IBiomeWrapper biome, IBlockStateWrapper blockState)
	{
		this.biome = biome;
		this.blockState = blockState;
	}
	
	//endregion
	
	
	
	//===========//
	// overrides //
	//===========//
	//region
	
	/** 
	 * Reminder: this hash code won't always be unique, collisions can occur;
	 * because of that this hash shouldn't be the only unique identifier for this object.
	 */
	@Override
	public int hashCode()
	{
		// cache the hash code to improve speed
		if (!this.hashGenerated)
		{
			this.hashCode = generateHashCode(this);
			this.hashGenerated = true;
		}
		
		return this.hashCode;
	}
	private static int generateHashCode(BlockBiomeWrapperPair pair) { return generateHashCode(pair.biome, pair.blockState); }
	private static int generateHashCode(IBiomeWrapper biome, IBlockStateWrapper blockState)
	{
		final int prime = 31;
		
		int result = 1;
		// the biome and blockstate hashcode should be already calculated by the time
		// we get here, so this operation should be very fast
		result = prime * result + (biome == null ? 0 : biome.hashCode());
		result = prime * result + (blockState == null ? 0 : blockState.hashCode());
		return result;
	}
	
	@Override
	public boolean equals(Object otherObj)
	{
		if (otherObj == this)
		{
			return true;
		}
		
		if (!(otherObj instanceof BlockBiomeWrapperPair))
		{
			return false;
		}
		
		BlockBiomeWrapperPair other = (BlockBiomeWrapperPair) otherObj;
		return other.biome.getSerialString().equals(this.biome.getSerialString())
				&& other.blockState.getSerialString().equals(this.blockState.getSerialString());
	}
	
	@Override
	public String toString() { return this.serialize(); }
	
	//endregion
	
	
	
	//================//
	// cache handling //
	//================//
	//region
	
	public static void clearCache()
	{
		for (int i = 0; i < CACHE_SIZE; i++)
		{
			CACHED_PAIRS.lazySet(i, null);
		}
	}
	
	//endregion
	
	
	
	//=============//
	// serializing //
	//=============//
	//region
	
	public String serialize() 
	{
		if (this.serialString == null)
		{
			this.serialString = this.biome.getSerialString() + FullDataPointIdMap.BLOCK_STATE_SEPARATOR_STRING + this.blockState.getSerialString();
		}
		
		return this.serialString;
	}
	
	//endregion	
	
	
	
}