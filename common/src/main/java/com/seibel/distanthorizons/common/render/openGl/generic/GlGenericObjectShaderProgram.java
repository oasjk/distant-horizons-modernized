package com.seibel.distanthorizons.common.render.openGl.generic;

import com.seibel.distanthorizons.api.interfaces.override.rendering.IDhApiGenericObjectShaderProgram;
import com.seibel.distanthorizons.api.interfaces.render.IDhApiRenderableBoxGroup;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.seibel.distanthorizons.api.objects.math.DhApiVec3d;
import com.seibel.distanthorizons.api.objects.math.DhApiVec3i;
import com.seibel.distanthorizons.api.objects.render.DhApiRenderableBox;
import com.seibel.distanthorizons.api.objects.render.DhApiRenderableBoxGroupShading;
import com.seibel.distanthorizons.common.render.openGl.glObject.shader.GlShaderProgram;
import com.seibel.distanthorizons.common.render.openGl.glObject.vertexAttribute.GlAbstractVertexAttribute;
import com.seibel.distanthorizons.common.render.openGl.glObject.vertexAttribute.GlVertexPointer;
import com.seibel.distanthorizons.common.wrappers.misc.LightMapWrapper;
import com.seibel.distanthorizons.core.render.renderer.RenderableBoxGroup;
import com.seibel.distanthorizons.core.util.LodUtil;
import com.seibel.distanthorizons.core.util.math.DhMat4f;
import com.seibel.distanthorizons.core.util.math.DhVec3f;

public class GlGenericObjectShaderProgram extends GlShaderProgram implements IDhApiGenericObjectShaderProgram
{
	public static final String VERTEX_SHADER_INSTANCED_PATH = "assets/distanthorizons/shaders/generic/gl/instanced/vert.vert";
	public static final String VERTEX_SHADER_DIRECT_PATH = "assets/distanthorizons/shaders/generic/gl/direct/vert.vert";
	public static final String FRAGMENT_SHADER_INSTANCED_PATH = "assets/distanthorizons/shaders/generic/gl/instanced/frag.frag";
	public static final String FRAGMENT_SHADER_DIRECT_PATH = "assets/distanthorizons/shaders/generic/gl/direct/frag.frag";
	
	public final GlAbstractVertexAttribute va;
	
	
	// shader uniforms
	private final int directShaderTransformUniform;
	private final int directShaderColorUniform;
	
	private final int instancedShaderOffsetChunkUniform;
	private final int instancedShaderOffsetSubChunkUniform;
	private final int instancedShaderCameraChunkPosUniform;
	private final int instancedShaderCameraSubChunkPosUniform;
	private final int instancedShaderProjectionModelViewMatrixUniform;
	
	private final int lightMapUniform;
	private final int skyLightUniform;
	private final int blockLightUniform;
	
	private final int northShadingUniform;
	private final int southShadingUniform;
	private final int eastShadingUniform;
	private final int westShadingUniform;
	private final int topShadingUniform;
	private final int bottomShadingUniform;
	
	// Reusable temporaries and per-pass uniform caching (render thread only)
	private final DhMat4f tempProjectionMvmMatrix = new DhMat4f();
	private final DhApiVec3d tempOriginPos = new DhApiVec3d();
	private final DhApiVec3i tempOffsetChunkPos = new DhApiVec3i();
	private final DhVec3f tempOffsetSubChunkPos = new DhVec3f();
	private final DhApiVec3i tempCameraChunkPos = new DhApiVec3i();
	private final DhVec3f tempCameraSubChunkPos = new DhVec3f();
	private boolean frameUniformsUploaded = false;
	private boolean groupUniformCacheValid = false;
	private int lastOffsetChunkX;
	private int lastOffsetChunkY;
	private int lastOffsetChunkZ;
	private float lastOffsetSubChunkX;
	private float lastOffsetSubChunkY;
	private float lastOffsetSubChunkZ;
	private int lastSkyLight = Integer.MIN_VALUE;
	private int lastBlockLight = Integer.MIN_VALUE;
	private DhApiRenderableBoxGroupShading lastShading = null;
	
	
	
	//=============//
	// constructor //
	//=============//
	
	public GlGenericObjectShaderProgram(boolean useInstancedRendering)
	{
		super(
				useInstancedRendering ? VERTEX_SHADER_INSTANCED_PATH : VERTEX_SHADER_DIRECT_PATH,
				useInstancedRendering ? FRAGMENT_SHADER_INSTANCED_PATH : FRAGMENT_SHADER_DIRECT_PATH,
				"vPosition"
		);
		
		this.va = GlAbstractVertexAttribute.create();
		this.va.bind();
		// Pos
		this.va.setVertexAttribute(0, 0, GlVertexPointer.addVec3Pointer(false));
		this.va.completeAndCheck(Float.BYTES * 3);
		
		this.directShaderTransformUniform = this.tryGetUniformLocation("uTransform");
		this.directShaderColorUniform = this.tryGetUniformLocation("uColor");
		
		this.instancedShaderOffsetChunkUniform = this.tryGetUniformLocation("uOffsetChunk");
		this.instancedShaderOffsetSubChunkUniform = this.tryGetUniformLocation("uOffsetSubChunk");
		this.instancedShaderCameraChunkPosUniform = this.tryGetUniformLocation("uCameraPosChunk");
		this.instancedShaderCameraSubChunkPosUniform = this.tryGetUniformLocation("uCameraPosSubChunk");
		this.instancedShaderProjectionModelViewMatrixUniform = this.tryGetUniformLocation("uProjectionMvm");
		
		this.lightMapUniform = this.getUniformLocation("uLightMap");
		this.skyLightUniform = this.getUniformLocation("uSkyLight");
		this.blockLightUniform = this.getUniformLocation("uBlockLight");
		this.northShadingUniform = this.getUniformLocation("uNorthShading");
		this.southShadingUniform = this.getUniformLocation("uSouthShading");
		this.eastShadingUniform = this.getUniformLocation("uEastShading");
		this.westShadingUniform = this.getUniformLocation("uWestShading");
		this.topShadingUniform = this.getUniformLocation("uTopShading");
		this.bottomShadingUniform = this.getUniformLocation("uBottomShading");
		
	}
	
	
	
	//=========//
	// methods //
	//=========//
	
	@Override
	public void bind(DhApiRenderParam renderEventParam)
	{
		super.bind();
		this.va.bind();
		this.frameUniformsUploaded = false;
		this.groupUniformCacheValid = false;
		this.lastSkyLight = Integer.MIN_VALUE;
		this.lastBlockLight = Integer.MIN_VALUE;
		this.lastShading = null;
	}
	@Override
	public void unbind()
	{
		this.frameUniformsUploaded = false;
		this.groupUniformCacheValid = false;
		this.lastSkyLight = Integer.MIN_VALUE;
		this.lastBlockLight = Integer.MIN_VALUE;
		this.lastShading = null;
		super.unbind();
		this.va.unbind();
	}
	
	@Override
	public void free()
	{
		this.va.free();
		super.free();
	}
	
	@Override
	public void bindVertexBuffer(int vbo) { this.va.bindBufferToAllBindingPoints(vbo); }
	
	@Override
	public void fillIndirectUniformData(
			DhApiRenderParam renderParameters,
			DhApiRenderableBoxGroupShading shading, IDhApiRenderableBoxGroup boxGroup,
			DhApiVec3d camPos
		)
	{
		if (!this.frameUniformsUploaded)
		{
			this.frameUniformsUploaded = true;
			
			this.tempProjectionMvmMatrix.set(renderParameters.dhProjectionMatrix);
			this.tempProjectionMvmMatrix.multiply(renderParameters.dhModelViewMatrix);
			this.setUniform(this.instancedShaderProjectionModelViewMatrixUniform, this.tempProjectionMvmMatrix);
			
			this.tempCameraChunkPos.x = LodUtil.getChunkPosFromDouble(camPos.x);
			this.tempCameraChunkPos.y = LodUtil.getChunkPosFromDouble(camPos.y);
			this.tempCameraChunkPos.z = LodUtil.getChunkPosFromDouble(camPos.z);
			this.setUniform(this.instancedShaderCameraChunkPosUniform, this.tempCameraChunkPos);
			
			this.tempCameraSubChunkPos.x = LodUtil.getSubChunkPosFromDouble(camPos.x);
			this.tempCameraSubChunkPos.y = LodUtil.getSubChunkPosFromDouble(camPos.y);
			this.tempCameraSubChunkPos.z = LodUtil.getSubChunkPosFromDouble(camPos.z);
			this.setUniform(this.instancedShaderCameraSubChunkPosUniform, this.tempCameraSubChunkPos);
			
			this.setUniform(this.lightMapUniform, LightMapWrapper.GL_DH_BOUND_INDEX);
		}
		
		final DhApiVec3d origin;
		if (boxGroup instanceof RenderableBoxGroup)
		{
			((RenderableBoxGroup) boxGroup).copyOriginBlockPos(this.tempOriginPos);
			origin = this.tempOriginPos;
		}
		else
		{
			origin = boxGroup.getOriginBlockPos();
		}
		
		int offsetChunkX = LodUtil.getChunkPosFromDouble(origin.x);
		int offsetChunkY = LodUtil.getChunkPosFromDouble(origin.y);
		int offsetChunkZ = LodUtil.getChunkPosFromDouble(origin.z);
		if (!this.groupUniformCacheValid
			|| offsetChunkX != this.lastOffsetChunkX
			|| offsetChunkY != this.lastOffsetChunkY
			|| offsetChunkZ != this.lastOffsetChunkZ)
		{
			this.lastOffsetChunkX = offsetChunkX;
			this.lastOffsetChunkY = offsetChunkY;
			this.lastOffsetChunkZ = offsetChunkZ;
			this.tempOffsetChunkPos.x = offsetChunkX;
			this.tempOffsetChunkPos.y = offsetChunkY;
			this.tempOffsetChunkPos.z = offsetChunkZ;
			this.setUniform(this.instancedShaderOffsetChunkUniform, this.tempOffsetChunkPos);
		}
		
		float offsetSubChunkX = LodUtil.getSubChunkPosFromDouble(origin.x);
		float offsetSubChunkY = LodUtil.getSubChunkPosFromDouble(origin.y);
		float offsetSubChunkZ = LodUtil.getSubChunkPosFromDouble(origin.z);
		if (!this.groupUniformCacheValid
			|| offsetSubChunkX != this.lastOffsetSubChunkX
			|| offsetSubChunkY != this.lastOffsetSubChunkY
			|| offsetSubChunkZ != this.lastOffsetSubChunkZ)
		{
			this.lastOffsetSubChunkX = offsetSubChunkX;
			this.lastOffsetSubChunkY = offsetSubChunkY;
			this.lastOffsetSubChunkZ = offsetSubChunkZ;
			this.tempOffsetSubChunkPos.x = offsetSubChunkX;
			this.tempOffsetSubChunkPos.y = offsetSubChunkY;
			this.tempOffsetSubChunkPos.z = offsetSubChunkZ;
			this.setUniform(this.instancedShaderOffsetSubChunkUniform, this.tempOffsetSubChunkPos);
		}
		this.groupUniformCacheValid = true;
		
		int skyLight = boxGroup.getSkyLight();
		if (skyLight != this.lastSkyLight)
		{
			this.lastSkyLight = skyLight;
			this.setUniform(this.skyLightUniform, skyLight);
		}
		int blockLight = boxGroup.getBlockLight();
		if (blockLight != this.lastBlockLight)
		{
			this.lastBlockLight = blockLight;
			this.setUniform(this.blockLightUniform, blockLight);
		}
		
		if (this.lastShading != shading)
		{
			this.lastShading = shading;
			this.setUniform(this.northShadingUniform, shading.north);
			this.setUniform(this.southShadingUniform, shading.south);
			this.setUniform(this.eastShadingUniform, shading.east);
			this.setUniform(this.westShadingUniform, shading.west);
			this.setUniform(this.topShadingUniform, shading.top);
			this.setUniform(this.bottomShadingUniform, shading.bottom);
		}
	}
	
	
	@Override 
	public void fillSharedDirectUniformData(
			DhApiRenderParam renderParameters, 
			DhApiRenderableBoxGroupShading shading, IDhApiRenderableBoxGroup boxGroup, 
			DhApiVec3d camPos)
	{
		
		this.setUniform(this.lightMapUniform, LightMapWrapper.GL_DH_BOUND_INDEX);
		this.setUniform(this.skyLightUniform, boxGroup.getSkyLight());
		this.setUniform(this.blockLightUniform, boxGroup.getBlockLight());
		
		
		this.setUniform(this.northShadingUniform, shading.north);
		this.setUniform(this.southShadingUniform, shading.south);
		this.setUniform(this.eastShadingUniform, shading.east);
		this.setUniform(this.westShadingUniform, shading.west);
		this.setUniform(this.topShadingUniform, shading.top);
		this.setUniform(this.bottomShadingUniform, shading.bottom);
		
	}
	
	public void fillDirectUniformData(
			DhApiRenderParam renderParameters,
			IDhApiRenderableBoxGroup boxGroup, DhApiRenderableBox box, 
			DhApiVec3d camPos)
	{
		DhMat4f projectionMvmMatrix = new DhMat4f(renderParameters.dhProjectionMatrix);
		projectionMvmMatrix.multiply(renderParameters.dhModelViewMatrix);
		
		DhMat4f boxTransform = DhMat4f.createTranslateMatrix(
				(float) (box.minPos.x + boxGroup.getOriginBlockPos().x - camPos.x),
				(float) (box.minPos.y + boxGroup.getOriginBlockPos().y - camPos.y),
				(float) (box.minPos.z + boxGroup.getOriginBlockPos().z - camPos.z));
		boxTransform.multiply(DhMat4f.createScaleMatrix(
				(float) (box.maxPos.x - box.minPos.x),
				(float) (box.maxPos.y - box.minPos.y),
				(float) (box.maxPos.z - box.minPos.z)));
		projectionMvmMatrix.multiply(boxTransform);
		this.setUniform(this.directShaderTransformUniform, projectionMvmMatrix);
		
		this.setUniform(this.directShaderColorUniform, box.color);
		
	}
	
	
	
	@Override
	public int getId() { return this.id; }
	
	/** The base DH render program should always render */
	@Override
	public boolean overrideThisFrame() { return true; }
	
}
