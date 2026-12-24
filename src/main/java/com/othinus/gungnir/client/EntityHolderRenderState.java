package com.othinus.gungnir.client;

import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.Entity;

/**
 * 1.21.4 通用实体渲染状态容器：在 Render Thread 顺序执行 updateRenderState -> render 期间安全携带实体只读引用与帧插值。
 */
public class EntityHolderRenderState<T extends Entity> extends EntityRenderState {
    public T entity;
    public float tickDelta;
}
