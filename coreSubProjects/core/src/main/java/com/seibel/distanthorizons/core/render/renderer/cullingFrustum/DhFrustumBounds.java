package com.seibel.distanthorizons.core.render.renderer.cullingFrustum;

import com.seibel.distanthorizons.api.interfaces.override.rendering.IDhApiCullingFrustum;
import com.seibel.distanthorizons.api.objects.math.DhApiMat4f;
import com.seibel.distanthorizons.coreapi.interfaces.dependencyInjection.IOverrideInjector;
import com.seibel.distanthorizons.core.util.math.DhMat4f;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;


public class DhFrustumBounds implements IDhApiCullingFrustum
{
	private final FrustumIntersection frustum;
	private final Vector3f boundsMin = new Vector3f();
	private final Vector3f boundsMax = new Vector3f();
	private final Matrix4f tempWorldViewProjection = new Matrix4f();
	private final Matrix4f tempWorldViewProjectionInv = new Matrix4f();
	public float worldMinY;
	public float worldMaxY;
	
	
	
	//=============//
	// constructor //
	//=============//
	
	public DhFrustumBounds()
	{
		this.frustum = new FrustumIntersection();
	}
	
	
	
	//=========//
	// methods //
	//=========//
	
	@Override
	public void update(int worldMinBlockY, int worldMaxBlockY, DhApiMat4f dhWorldViewProjection)
	{
		this.worldMinY = worldMinBlockY;
		this.worldMaxY = worldMaxBlockY;
		
		this.tempWorldViewProjection.set(
			dhWorldViewProjection.m00, dhWorldViewProjection.m10, dhWorldViewProjection.m20, dhWorldViewProjection.m30,
			dhWorldViewProjection.m01, dhWorldViewProjection.m11, dhWorldViewProjection.m21, dhWorldViewProjection.m31,
			dhWorldViewProjection.m02, dhWorldViewProjection.m12, dhWorldViewProjection.m22, dhWorldViewProjection.m32,
			dhWorldViewProjection.m03, dhWorldViewProjection.m13, dhWorldViewProjection.m23, dhWorldViewProjection.m33
		);
		this.frustum.set(this.tempWorldViewProjection);
		
		this.tempWorldViewProjectionInv.set(this.tempWorldViewProjection).invert();
		this.tempWorldViewProjectionInv.frustumAabb(this.boundsMin, this.boundsMax);
	}
	
	@Override
	public boolean intersects(int lodBlockPosMinX, int lodBlockPosMinZ, int lodBlockWidth, int lodDetailLevel)
	{
		return this.frustum.testAab(
			(float) lodBlockPosMinX, this.worldMinY, (float) lodBlockPosMinZ,
			(float) (lodBlockPosMinX + lodBlockWidth), this.worldMaxY, (float) (lodBlockPosMinZ + lodBlockWidth));
	}
	
	
	
	//=====================//
	// overridable methods //
	//=====================//
	
	@Override 
	public int getPriority() { return IOverrideInjector.CORE_PRIORITY; }
	
}
