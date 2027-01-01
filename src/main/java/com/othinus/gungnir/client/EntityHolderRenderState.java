package com.othinus.gungnir.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

/**
 * 1.21.4 通用实体渲染状态容器：在 Render Thread 顺序执行 extractRenderState -> render 期间安全携带实体只读引用与帧插值。
 */
public class EntityHolderRenderState<T extends Entity> extends EntityRenderState {
    public T entity;
    public float partialTick;
}
