package com.seibel.distanthorizons.common.render.openGl.generic;

import com.seibel.distanthorizons.api.objects.render.DhApiRenderableBox;
import com.seibel.distanthorizons.common.wrappers.minecraft.MinecraftGLWrapper;
import com.seibel.distanthorizons.core.logging.DhLogger;
import com.seibel.distanthorizons.core.logging.DhLoggerBuilder;
import com.seibel.distanthorizons.core.render.renderer.RenderableBoxGroup;
import com.seibel.distanthorizons.core.util.LodUtil;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.objects.IDhApiGenericObjectVertexBufferContainer;
import org.lwjgl.opengl.ARBInstancedArrays;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;

import static com.seibel.distanthorizons.lwjgl.LWJGLServiceProvider.LWJGL;

import java.awt.*;
import java.util.List;

/**
 * For use by {@link RenderableBoxGroup}.
 * Packs all per-instance attributes into a single interleaved GPU buffer to
 * minimize GL bind/pointer calls and Java heap retention.
 * 
 * @see RenderableBoxGroup
 */
public class GlGenericObjectVertexContainer implements IDhApiGenericObjectVertexBufferContainer
{
	private static final DhLogger LOGGER = new DhLoggerBuilder().build();
	
	private static final MinecraftGLWrapper GLMC = MinecraftGLWrapper.INSTANCE;
	
	// Interleaved layout (14 x 4-byte ints = 56 bytes per box instance):
	// [0..3]   vec4  color        (float RGBA)
	// [4..6]   vec3  scale        (float XYZ)
	// [7..9]   ivec3 chunkPos     (int   XYZ)
	// [10..12] vec3  subChunkPos  (float XYZ)
	// [13]     int   material     (int)
	public static final int INTS_PER_INSTANCE = 14;
	public static final int STRIDE_BYTES = INTS_PER_INSTANCE * Integer.BYTES;
	public static final long COLOR_OFFSET = 0L;
	public static final long SCALE_OFFSET = 4L * Float.BYTES;
	public static final long CHUNK_POS_OFFSET = 7L * Float.BYTES;
	public static final long SUB_CHUNK_POS_OFFSET = 10L * Float.BYTES;
	public static final long MATERIAL_OFFSET = 13L * Float.BYTES;
	
	
	
	public int instanceVbo = 0;
	public int vaoId = 0;
	
	public int[] packedInstanceData = null;
	
	public int uploadedBoxCount = 0;
	
	private EState state = EState.NEW;
	@Override 
	public EState getState() { return this.state; }
	@Override 
	public void setState(EState state) { this.state = state; }
	
	
	
	//===========================//
	// render building/uploading //
	//===========================//
	//region
	
	public void updateCpuSideVertexData(List<DhApiRenderableBox> uploadBoxList)
	{
		int boxCount = uploadBoxList.size();
		this.uploadedBoxCount = boxCount;
		
		int requiredInts = boxCount * INTS_PER_INSTANCE;
		int[] packed = this.packedInstanceData;
		if (packed == null || packed.length != requiredInts)
		{
			packed = new int[requiredInts];
			this.packedInstanceData = packed;
		}
		
		for (int i = 0; i < boxCount; i++)
		{
			DhApiRenderableBox box = uploadBoxList.get(i);
			int base = i * INTS_PER_INSTANCE;
			
			Color color = box.color;
			packed[base]     = Float.floatToRawIntBits(color.getRed() / 255.0f);
			packed[base + 1] = Float.floatToRawIntBits(color.getGreen() / 255.0f);
			packed[base + 2] = Float.floatToRawIntBits(color.getBlue() / 255.0f);
			packed[base + 3] = Float.floatToRawIntBits(color.getAlpha() / 255.0f);
			
			packed[base + 4] = Float.floatToRawIntBits((float) (box.maxPos.x - box.minPos.x));
			packed[base + 5] = Float.floatToRawIntBits((float) (box.maxPos.y - box.minPos.y));
			packed[base + 6] = Float.floatToRawIntBits((float) (box.maxPos.z - box.minPos.z));
			
			packed[base + 7] = LodUtil.getChunkPosFromDouble(box.minPos.x);
			packed[base + 8] = LodUtil.getChunkPosFromDouble(box.minPos.y);
			packed[base + 9] = LodUtil.getChunkPosFromDouble(box.minPos.z);
			
			packed[base + 10] = Float.floatToRawIntBits(LodUtil.getSubChunkPosFromDouble(box.minPos.x));
			packed[base + 11] = Float.floatToRawIntBits(LodUtil.getSubChunkPosFromDouble(box.minPos.y));
			packed[base + 12] = Float.floatToRawIntBits(LodUtil.getSubChunkPosFromDouble(box.minPos.z));
			
			packed[base + 13] = box.material;
		}
	}
	
	@Override
	public void uploadDataToGpu()
	{
		if (this.instanceVbo == 0)
		{
			this.instanceVbo = GLMC.glGenBuffers();
		}
		
		int[] packed = this.packedInstanceData;
		if (packed == null)
		{
			return;
		}
		
		LWJGL.glBindBuffer(GL15.GL_ARRAY_BUFFER, this.instanceVbo);
		LWJGL.glBufferData(GL15.GL_ARRAY_BUFFER, packed, GL15.GL_STATIC_DRAW);
		// Release CPU staging array once uploaded to GPU to keep heap low
		this.packedInstanceData = null;
	}
	
	/**
	 * Binds this container's preconfigured VAO for DH's instanced generic shader,
	 * creating it once with all vertex/index/instance attribute bindings captured.
	 */
	public void bindOrCreateVao(
			int boxVboId, int boxIboId,
			boolean vertexAttribDivisorSupported, boolean instancedArraysSupported)
	{
		if (this.vaoId == 0)
		{
			this.vaoId = LWJGL.glGenVertexArrays();
			LWJGL.glBindVertexArray(this.vaoId);
			
			LWJGL.glBindBuffer(GL15.GL_ARRAY_BUFFER, boxVboId);
			LWJGL.glEnableVertexAttribArray(0);
			LWJGL.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 3 * Float.BYTES, 0);
			
			LWJGL.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, boxIboId);
			
			LWJGL.glBindBuffer(GL15.GL_ARRAY_BUFFER, this.instanceVbo);
			bindInterleavedAttributes();
			for (int i = 1; i <= 5; i++)
			{
				LWJGL.glEnableVertexAttribArray(i);
				if (vertexAttribDivisorSupported)
				{
					LWJGL.glVertexAttribDivisor(i, 1);
				}
				else if (instancedArraysSupported)
				{
					ARBInstancedArrays.glVertexAttribDivisorARB(i, 1);
				}
			}
		}
		else
		{
			LWJGL.glBindVertexArray(this.vaoId);
		}
	}
	
	/** Configures vertex attribute pointers 1..5 for the currently bound {@link #instanceVbo}. */
	public static void bindInterleavedAttributes()
	{
		LWJGL.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, STRIDE_BYTES, COLOR_OFFSET);
		LWJGL.glVertexAttribPointer(2, 3, GL11.GL_FLOAT, false, STRIDE_BYTES, SCALE_OFFSET);
		LWJGL.glVertexAttribIPointer(3, 3, GL11.GL_INT, STRIDE_BYTES, CHUNK_POS_OFFSET);
		LWJGL.glVertexAttribPointer(4, 3, GL11.GL_FLOAT, false, STRIDE_BYTES, SUB_CHUNK_POS_OFFSET);
		LWJGL.glVertexAttribIPointer(5, 1, GL11.GL_INT, STRIDE_BYTES, MATERIAL_OFFSET);
	}
	
	//endregion
	
	
	
	//================//
	// base overrides //
	//================//
	//region
	
	@Override
	public void close()
	{
		if (this.vaoId != 0)
		{
			LWJGL.glDeleteVertexArrays(this.vaoId);
			this.vaoId = 0;
		}
		if (this.instanceVbo != 0)
		{
			GLMC.glDeleteBuffers(this.instanceVbo);
			this.instanceVbo = 0;
		}
		this.packedInstanceData = null;
	}
	
	//endregion
	
	
	
	
	
}
