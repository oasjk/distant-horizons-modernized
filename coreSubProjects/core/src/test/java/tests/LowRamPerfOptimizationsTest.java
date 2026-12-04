package tests;

import com.seibel.distanthorizons.api.enums.config.EDhApiDataCompressionMode;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiRenderPass;
import com.seibel.distanthorizons.api.enums.worldGeneration.EDhApiWorldGenerationStep;
import com.seibel.distanthorizons.api.enums.config.EDhApiWorldCompressionMode;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.seibel.distanthorizons.api.objects.math.DhApiMat4f;
import com.seibel.distanthorizons.core.dataObjects.BlockBiomeWrapperPair;
import com.seibel.distanthorizons.core.dataObjects.fullData.FullDataPointIdMap;
import com.seibel.distanthorizons.core.dataObjects.fullData.sources.FullDataSourceV2;
import com.seibel.distanthorizons.core.dataObjects.render.ColumnRenderSource;
import com.seibel.distanthorizons.core.dataObjects.render.columnViews.ColumnRenderView;
import com.seibel.distanthorizons.core.enums.EDhDirection;
import com.seibel.distanthorizons.core.multiplayer.fullData.FullDataPayloadReceiver;
import com.seibel.distanthorizons.core.network.messages.fullData.FullDataSplitMessage;
import com.seibel.distanthorizons.core.pos.DhSectionPos;
import com.seibel.distanthorizons.core.util.FullDataPointUtil;
import com.seibel.distanthorizons.core.util.objects.dataStreams.DhDataInputStream;
import com.seibel.distanthorizons.core.util.objects.dataStreams.DhDataOutputStream;
import com.seibel.distanthorizons.core.util.objects.pooling.PhantomArrayList.ByteBufferCheckoutWrapper;
import com.seibel.distanthorizons.core.util.objects.pooling.PhantomArrayList.PhantomArrayListCheckout;
import com.seibel.distanthorizons.core.util.objects.pooling.PhantomArrayList.PhantomArrayListPool;
import com.seibel.distanthorizons.core.util.objects.pooling.StringPool;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.bytes.ByteArrayList;
import it.unimi.dsi.fastutil.chars.CharArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import org.junit.Assert;
import org.junit.Test;
import testItems.wrappers.TestBiomeWrapper;
import testItems.wrappers.TestBlockStateWrapper;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;

public class LowRamPerfOptimizationsTest
{
	@Test
	public void testStringPoolInterningAndClear()
	{
		StringPool.INSTANCE.clear();
		CharArrayList charsA = new CharArrayList("minecraft:stone_STATE_{variant=granite}".toCharArray());
		CharArrayList charsB = new CharArrayList("minecraft:stone_STATE_{variant=granite}".toCharArray());
		CharArrayList charsC = new CharArrayList("minecraft:oak_leaves_STATE_{persistent=true}".toCharArray());
		
		String s1 = StringPool.INSTANCE.getPooledString(charsA);
		String s2 = StringPool.INSTANCE.getPooledString(charsB);
		String s3 = StringPool.INSTANCE.getPooledString(charsC);
		
		Assert.assertSame("Equal char sequences should return the exact pooled String instance", s1, s2);
		Assert.assertEquals("minecraft:oak_leaves_STATE_{persistent=true}", s3);
		Assert.assertEquals("", StringPool.INSTANCE.getPooledString(new CharArrayList(0)));
		Assert.assertTrue(StringPool.INSTANCE.approximateSize() >= 2);
		
		StringPool.INSTANCE.clear();
		Assert.assertEquals(0, StringPool.INSTANCE.approximateSize());
	}
	
	@Test
	public void testByteBufferCheckoutWrapperDoesNotReallocateOnShrinkAndRegrow()
	{
		ByteBufferCheckoutWrapper wrapper = new ByteBufferCheckoutWrapper(65_536);
		ByteBuffer initialBuffer = wrapper.buffer;
		Assert.assertEquals(65_536, initialBuffer.capacity());
		Assert.assertEquals(65_536, wrapper.bufferSlice.limit());
		
		// Shrink to 4 KB
		wrapper.clearAndSetSize(4_096);
		Assert.assertSame("Shrinking should retain backing direct buffer", initialBuffer, wrapper.buffer);
		Assert.assertEquals(4_096, wrapper.bufferSlice.limit());
		
		// Regrow to 16 KB (<= 64 KB capacity)
		wrapper.clearAndSetSize(16_384);
		Assert.assertSame("Regrowing within existing capacity must NOT reallocate direct buffer", initialBuffer, wrapper.buffer);
		Assert.assertEquals(16_384, wrapper.bufferSlice.limit());
		
		// Grow beyond capacity (128 KB)
		wrapper.clearAndSetSize(131_072);
		Assert.assertNotSame(initialBuffer, wrapper.buffer);
		Assert.assertEquals(131_072, wrapper.buffer.capacity());
		Assert.assertEquals(131_072, wrapper.bufferSlice.limit());
	}
	
	@Test
	public void testPhantomArrayListPoolCap()
	{
		PhantomArrayListPool boundedPool = new PhantomArrayListPool("TestBoundedPool", 2);
		ArrayList<PhantomArrayListCheckout> checkouts = new ArrayList<>();
		for (int i = 0; i < 5; i++)
		{
			checkouts.add(boundedPool.checkoutByteArrays(1));
		}
		for (PhantomArrayListCheckout checkout : checkouts)
		{
			checkout.close();
		}
		
		// Only 2 checkouts should be retained; subsequent checkouts beyond 2 should allocate fresh ones
		PhantomArrayListCheckout c1 = boundedPool.checkoutByteArrays(1);
		PhantomArrayListCheckout c2 = boundedPool.checkoutByteArrays(1);
		PhantomArrayListCheckout c3 = boundedPool.checkoutByteArrays(1);
		Assert.assertTrue(checkouts.contains(c1));
		Assert.assertTrue(checkouts.contains(c2));
		Assert.assertFalse("3rd checkout must be fresh because pool cap is 2", checkouts.contains(c3));
		c1.close();
		c2.close();
		c3.close();
	}
	
	@Test
	public void testFullDataPointIdMapLookupAndClear()
	{
		BlockBiomeWrapperPair.clearCache();
		long pos = DhSectionPos.encode((byte) 6, 0, 0);
		FullDataPointIdMap map = new FullDataPointIdMap(pos);
		
		TestBiomeWrapper plains = new TestBiomeWrapper("minecraft:plains");
		TestBlockStateWrapper stone = new TestBlockStateWrapper("minecraft:stone");
		TestBlockStateWrapper dirt = new TestBlockStateWrapper("minecraft:dirt");
		
		int id0 = map.addIfNotPresentAndGetId(plains, stone);
		int id1 = map.addIfNotPresentAndGetId(plains, dirt);
		int id0Again = map.addIfNotPresentAndGetId(plains, stone);
		
		Assert.assertEquals(0, id0);
		Assert.assertEquals(1, id1);
		Assert.assertEquals(id0, id0Again);
		
		map.clear(pos);
		Assert.assertEquals(0, map.size());
		Assert.assertEquals(0, map.addIfNotPresentAndGetId(plains, dirt));
	}
	
	@Test
	public void testZeroCopyDataStreamRoundTripAllModes() throws IOException
	{
		EDhApiDataCompressionMode[] modes = new EDhApiDataCompressionMode[]
		{
			EDhApiDataCompressionMode.UNCOMPRESSED,
			EDhApiDataCompressionMode.LZ4,
			EDhApiDataCompressionMode.Z_STD_BLOCK
		};
		
		PhantomArrayListPool pool = new PhantomArrayListPool("TestStreamPool", 4);
		for (EDhApiDataCompressionMode mode : modes)
		{
			ByteArrayList compressed = new ByteArrayList();
			// Ensure backing array is larger than size() to verify exact length slicing
			compressed.ensureCapacity(4096);
			try (DhDataOutputStream out = DhDataOutputStream.create(mode, compressed))
			{
				out.writeInt(123456789);
				out.writeUTF("minecraft:plains_DH-BSW_minecraft:stone");
			}
			
			try (PhantomArrayListCheckout checkout = pool.checkoutByteArrays(1);
				DhDataInputStream in = DhDataInputStream.create(compressed, mode, checkout))
			{
				Assert.assertEquals(123456789, in.readInt());
				Assert.assertEquals("minecraft:plains_DH-BSW_minecraft:stone", in.readUTF());
			}
		}
	}
	
	@Test
	public void testSetSingleColumnPreservesPooledList()
	{
		long pos = DhSectionPos.encode((byte) 6, 0, 0);
		try (FullDataSourceV2 dataSource = FullDataSourceV2.createEmpty(pos))
		{
			LongArrayList pooledCol = dataSource.getColumnAtRelPos(3, 4);
			LongArrayList incoming = new LongArrayList(2);
			incoming.add(42L);
			incoming.add(99L);
			
			dataSource.setSingleColumn(incoming, 3, 4, EDhApiWorldGenerationStep.FEATURES, EDhApiWorldCompressionMode.VISUALLY_EQUAL);
			Assert.assertSame("Pooled LongArrayList reference should be reused in-place", pooledCol, dataSource.getColumnAtRelPos(3, 4));
			Assert.assertEquals(incoming, dataSource.getColumnAtRelPos(3, 4));
		}
	}
	
	@Test
	public void testFullDataPayloadReceiverReleasesBuffersOnClose()
	{
		ByteBuf chunk = Unpooled.buffer(16);
		chunk.writeBytes(new byte[] { 1, 2, 3, 4 });
		Assert.assertEquals(1, chunk.refCnt());
		
		FullDataPayloadReceiver receiver = new FullDataPayloadReceiver();
		FullDataSplitMessage msg = new FullDataSplitMessage(77, chunk, true);
		receiver.receiveChunk(msg);
		receiver.close();
		
		Assert.assertEquals("Closing receiver must release Netty chunk buffer", 0, chunk.refCnt());
	}
	
	@Test
	public void testColumnRenderSourceSubRegionSizingAndIndexing()
	{
		// Detail level 8 -> dataDetailLevel 2 (avoids block model singleton initialization in unit test)
		long pos = DhSectionPos.encode((byte) 8, 0, 0);
		int slices = 4;
		try (ColumnRenderSource strip = ColumnRenderSource.createEmpty(pos, slices, -64, null, 0, ColumnRenderSource.WIDTH - 1, ColumnRenderSource.WIDTH - 1, ColumnRenderSource.WIDTH - 1);
			ColumnRenderView view = ColumnRenderView.getPooled())
		{
			Assert.assertEquals(64 * slices, strip.renderDataContainer.size());
			Assert.assertEquals(64, strip.voidRenderDataContainer.size());
			
			strip.populateColumnView(view, 5, ColumnRenderSource.WIDTH - 1);
			view.set(0, 123456L);
			
			strip.populateColumnView(view, 5, ColumnRenderSource.WIDTH - 1);
			Assert.assertEquals(123456L, view.get(0));
			
			boolean threwOutOfBounds = false;
			try
			{
				strip.populateColumnView(view, 5, 0);
			}
			catch (IllegalArgumentException expected)
			{
				threwOutOfBounds = true;
			}
			Assert.assertTrue("Columns outside strip bounds should throw IllegalArgumentException", threwOutOfBounds);
		}
		
		try (ColumnRenderSource corner = ColumnRenderSource.createEmpty(pos, slices, -64, null, ColumnRenderSource.WIDTH - 1, ColumnRenderSource.WIDTH - 1, ColumnRenderSource.WIDTH - 1, ColumnRenderSource.WIDTH - 1);
			ColumnRenderView view = ColumnRenderView.getPooled())
		{
			Assert.assertEquals(slices, corner.renderDataContainer.size());
			Assert.assertEquals(1, corner.voidRenderDataContainer.size());
			
			corner.populateColumnView(view, ColumnRenderSource.WIDTH - 1, ColumnRenderSource.WIDTH - 1);
			view.set(2, 987654L);
			
			Assert.assertEquals(987654L, corner.getDataPoint(ColumnRenderSource.WIDTH - 1, ColumnRenderSource.WIDTH - 1, 2));
		}
	}
	
	@Test
	public void testFullDataSourceV2DirectionSliceUsesReducedMutableColumns()
	{
		long pos = DhSectionPos.encode((byte) 6, 0, 0);
		try (FullDataSourceV2 adjNorth = FullDataSourceV2.createEmptyForDirection(pos, EDhDirection.NORTH))
		{
			// Border row (z = 0) has dedicated mutable lists
			LongArrayList northCol = adjNorth.getColumnAtRelPos(12, 0);
			northCol.add(1234L);
			Assert.assertEquals(1, adjNorth.getColumnAtRelPos(12, 0).size());
			Assert.assertEquals(1234L, adjNorth.getColumnAtRelPos(12, 0).getLong(0));
			
			// Non-border columns share immutable EMPTY_DATA_POINT placeholder
			LongArrayList interiorA = adjNorth.getColumnAtRelPos(12, 1);
			LongArrayList interiorB = adjNorth.getColumnAtRelPos(25, 30);
			Assert.assertSame(interiorA, interiorB);
			Assert.assertEquals(1, interiorA.size());
			Assert.assertEquals(FullDataPointUtil.EMPTY_DATA_POINT, interiorA.getLong(0));
			
			boolean threwMutation = false;
			try
			{
				interiorA.clear();
			}
			catch (UnsupportedOperationException expected)
			{
				threwMutation = true;
			}
			Assert.assertTrue("Placeholder columns outside adjacent strip must reject mutation", threwMutation);
		}
	}
	
	@Test
	public void testPhantomArrayListPoolTrimsOversizedBackingArraysOnReturn()
	{
		PhantomArrayListPool pool = new PhantomArrayListPool("TrimTestPool", 2);
		ByteArrayList bloatedBytes;
		LongArrayList bloatedLongs;
		try (PhantomArrayListCheckout checkout = pool.checkoutArrays(1, 0, 1, 0, 0))
		{
			bloatedBytes = checkout.getByteArray(0, 128 * 1024);
			bloatedLongs = checkout.getLongArray(0, 1024);
			Assert.assertTrue(bloatedBytes.elements().length >= 128 * 1024);
			Assert.assertTrue(bloatedLongs.elements().length >= 1024);
		}
		
		Assert.assertTrue("Returned ByteArrayList backing array should be trimmed below 64 KiB cap", bloatedBytes.elements().length <= 64 * 1024);
		Assert.assertTrue("Returned LongArrayList backing array should be trimmed below 256 cap", bloatedLongs.elements().length <= 256);
	}
	
	@Test
	public void testDhApiRenderParamVersionGatedSync()
	{
		DhApiRenderParam parent = new DhApiRenderParam();
		DhApiRenderParam child = new DhApiRenderParam();
		
		DhApiMat4f mcProj = new DhApiMat4f();
		mcProj.m00 = 2.0f;
		DhApiMat4f mcMvm = new DhApiMat4f();
		mcMvm.m11 = 3.0f;
		DhApiMat4f dhProj = new DhApiMat4f();
		dhProj.m22 = 4.0f;
		DhApiMat4f dhMvm = new DhApiMat4f();
		dhMvm.m33 = 1.0f;
		
		testItems.worldGeneratorInjection.objects.LevelWrapperTest dummyLevel = new testItems.worldGeneratorInjection.objects.LevelWrapperTest();
		parent.update(EDhApiRenderPass.OPAQUE, null, 0.5f, 1.0f, 1000.0f, mcProj, mcMvm, dhProj, dhMvm, -64, dummyLevel, false);
		
		child.update(parent);
		Assert.assertEquals(2.0f, child.mcProjectionMatrix.m00, 0.0f);
		Assert.assertSame(dummyLevel, child.clientLevelWrapper);
		
		// Simulate clearLevelReferences() then repeated same-pass event update
		child.clearLevelReferences();
		Assert.assertNull(child.clientLevelWrapper);
		child.update(parent);
		Assert.assertSame("clientLevelWrapper must still be restored on cached pass sync", dummyLevel, child.clientLevelWrapper);
		Assert.assertEquals(4.0f, child.dhProjectionMatrix.m22, 0.0f);
		
		// Updating parent matrices must invalidate cached version and re-sync child
		dhProj.m22 = 9.5f;
		parent.update(EDhApiRenderPass.TRANSPARENT, null, 0.75f, 1.0f, 1000.0f, mcProj, mcMvm, dhProj, dhMvm, -64, dummyLevel, true);
		child.update(parent);
		Assert.assertEquals(9.5f, child.dhProjectionMatrix.m22, 0.0f);
		Assert.assertEquals(0.75f, child.partialTicks, 0.0f);
		Assert.assertTrue(child.vanillaFogEnabled);
	}
}
