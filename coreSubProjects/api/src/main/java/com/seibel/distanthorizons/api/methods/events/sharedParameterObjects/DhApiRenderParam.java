/*
 *    This file is part of the Distant Horizons mod
 *    licensed under the GNU LGPL v3 License.
 *
 *    Copyright (C) 2020 James Seibel
 *
 *    This program is free software: you can redistribute it and/or modify
 *    it under the terms of the GNU Lesser General Public License as published by
 *    the Free Software Foundation, version 3.
 *
 *    This program is distributed in the hope that it will be useful,
 *    but WITHOUT ANY WARRANTY; without even the implied warranty of
 *    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *    GNU Lesser General Public License for more details.
 *
 *    You should have received a copy of the GNU Lesser General Public License
 *    along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.seibel.distanthorizons.api.methods.events.sharedParameterObjects;

import com.seibel.distanthorizons.api.enums.rendering.EDhApiRenderPass;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.AbstractDhApiRenderDefinition;
import com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper;
import com.seibel.distanthorizons.api.methods.events.interfaces.IDhApiEventParam;
import com.seibel.distanthorizons.api.objects.math.DhApiMat4f;

/**
 * Contains information relevant to Distant Horizons and Minecraft rendering.
 *
 * @author James Seibel
 * @version 2025-12-23
 * @since API 1.0.0
 */
public class DhApiRenderParam implements IDhApiEventParam
{
	/** Indicates what render pass DH is currently rendering */
	public EDhApiRenderPass renderPass;
	
	/** Indicates how far into this tick the frame is. */
	public float partialTicks;
	
	/**
	 * Indicates DH's near clip plane, measured in blocks. 
	 * Note: this may change based on time, player speed, and other factors. 
	 */
	public float nearClipPlane;
	/**
	 * Indicates DH's far clip plane, measured in blocks. 
	 * Note: this may change based on time, player speed, and other factors. 
	 */
	public float farClipPlane;
	
	/** The projection matrix Minecraft is using to render this frame. */
	public final DhApiMat4f mcProjectionMatrix = new DhApiMat4f();
	/** The model view matrix Minecraft is using to render this frame. */
	public final DhApiMat4f mcModelViewMatrix = new DhApiMat4f();
	public final DhApiMat4f mcInverseMvmProjectionMatrix = new DhApiMat4f();
	
	/** The projection matrix Distant Horizons is using to render this frame. */
	public final DhApiMat4f dhProjectionMatrix = new DhApiMat4f();
	/** The model view matrix Distant Horizons is using to render this frame. */
	public final DhApiMat4f dhModelViewMatrix = new DhApiMat4f();
	/** combination of the MVM and projection matrices */
	public final DhApiMat4f dhMvmProjMatrix = new DhApiMat4f();
	public final DhApiMat4f dhInverseMvmProjectionMatrix = new DhApiMat4f();
	
	public int worldYOffset;
	
	/**
	 * The level currently being rendered.
	 * 
	 * @since API 5.1.0 
	 */
	public IDhApiLevelWrapper clientLevelWrapper;
	
	/**
	 * Defines how this frame will be rendered.
	 * 
	 * @since API 7.3.0
	 */
	public AbstractDhApiRenderDefinition renderDefinition;
	
	/**
	 * This will generally be true if the player is: <br>
	 * - blinded <br>
	 * - under lava/water <br>
	 * <br>
	 * In those cases some rendering logic may need to be changed
	 * to look correct.
	 * 
	 * @since API 7.3.0
	 */
	// @see DhRenderState#vanillaFogEnabled
	public boolean vanillaFogEnabled;
	
	/** Monotonic version incremented when this instance's pass-level data changes. */
	private long passDataVersion = 0L;
	/** Source param and version last synced into this instance by {@link #update(DhApiRenderParam)}. */
	private DhApiRenderParam lastSyncedParam = null;
	private long lastSyncedVersion = Long.MIN_VALUE;
	
	
	
	//==============//
	// constructors //
	//==============//
	//region
	
	public DhApiRenderParam() {}
	
	/** Internal DH method */
	public void update(DhApiRenderParam param) 
	{
		if (this.lastSyncedParam == param
			&& this.lastSyncedVersion == param.passDataVersion)
		{
			// All matrices and pass constants are unchanged for this pass;
			// only restore the level reference which may have been cleared between events.
			this.clientLevelWrapper = param.clientLevelWrapper;
			return;
		}
		
		this.renderDefinition = param.renderDefinition;
		this.renderPass = param.renderPass;
		this.partialTicks = param.partialTicks;
		this.farClipPlane = param.farClipPlane;
		this.nearClipPlane = param.nearClipPlane;
		
		this.mcProjectionMatrix.set(param.mcProjectionMatrix);
		this.mcModelViewMatrix.set(param.mcModelViewMatrix);
		this.mcInverseMvmProjectionMatrix.set(param.mcInverseMvmProjectionMatrix);
		
		this.dhProjectionMatrix.set(param.dhProjectionMatrix);
		this.dhModelViewMatrix.set(param.dhModelViewMatrix);
		this.dhMvmProjMatrix.set(param.dhMvmProjMatrix);
		this.dhInverseMvmProjectionMatrix.set(param.dhInverseMvmProjectionMatrix);
		
		this.worldYOffset = param.worldYOffset;
		this.clientLevelWrapper = param.clientLevelWrapper;
		this.vanillaFogEnabled = param.vanillaFogEnabled;
		
		this.lastSyncedParam = param;
		this.lastSyncedVersion = param.passDataVersion;
		this.passDataVersion++;
	}
	/** Internal DH method */
	public void update(
			EDhApiRenderPass renderPass, AbstractDhApiRenderDefinition renderDefinition,
			float newPartialTicks,
			float nearClipPlane, float farClipPlane,
			DhApiMat4f newMcProjectionMatrix, DhApiMat4f newMcModelViewMatrix,
			DhApiMat4f newDhProjectionMatrix, DhApiMat4f newDhModelViewMatrix,
			int worldYOffset,
			IDhApiLevelWrapper clientLevelWrapper,
			boolean vanillaFogEnabled
		)
	{
		this.renderDefinition = renderDefinition;
		
		this.renderPass = renderPass;
		
		this.partialTicks = newPartialTicks;
		
		this.farClipPlane = farClipPlane;
		this.nearClipPlane = nearClipPlane;
		
		// mc matricies
		{
			this.mcProjectionMatrix.set(newMcProjectionMatrix);
			this.mcModelViewMatrix.set(newMcModelViewMatrix);
			
			// inverse mvm Proj
			this.mcInverseMvmProjectionMatrix.set(newMcProjectionMatrix);
			this.mcInverseMvmProjectionMatrix.invert();
		}
		
		// dh matricies
		{
			this.dhProjectionMatrix.set(newDhProjectionMatrix);
			this.dhModelViewMatrix.set(newDhModelViewMatrix);
			
			// proj
			this.dhMvmProjMatrix.set(this.dhProjectionMatrix);
			this.dhMvmProjMatrix.multiply(this.dhModelViewMatrix);
			
			// inverse mvm Proj
			this.dhInverseMvmProjectionMatrix.set(this.dhMvmProjMatrix);
			this.dhInverseMvmProjectionMatrix.invert();
		}
		
		this.worldYOffset = worldYOffset;
		this.clientLevelWrapper = clientLevelWrapper;
		
		this.vanillaFogEnabled = vanillaFogEnabled;
		
		this.lastSyncedParam = null;
		this.passDataVersion++;
		
	}
	
	//endregion
	
	
	
	//================//
	// helper methods //
	//================//
	//region
	
	/** 
	 * Internal DH method <Br><Br>
	 * 
	 * Clearing the level reference is necessary so the level 
	 * can be garbage collected once the world closes.
	 */
	public void clearLevelReferences() { this.clientLevelWrapper = null; }
	
	/**
	 * Internal DH method. <br>
	 * Returns a monotonic counter that increments whenever pass-level matrices or render parameters change.
	 */
	public long getPassDataVersion() { return this.passDataVersion; }
	
	//endregion
	
	
	
	//================//
	// base overrides //
	//================//
	//region
	
	@Override
	public boolean getCopyBeforeFire() { return false; }
	
	@Override
	public DhApiRenderParam copy() { return this; }
	
	//endregion
	
	
	
}
