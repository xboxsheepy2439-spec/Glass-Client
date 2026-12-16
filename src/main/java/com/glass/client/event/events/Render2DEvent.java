package com.glass.client.event.events;

import com.glass.client.event.Event;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public class Render2DEvent extends Event {
    public final DrawContext context;
    public final RenderTickCounter tickCounter;
    public Render2DEvent(DrawContext context, RenderTickCounter tickCounter) { this.context = context; this.tickCounter = tickCounter; }
}
