package com.glass.client.util;

/** Duck interface injected into PlayerEntityRenderState to remember whether it renders the local player. */
public interface GlassStateAccess {
    boolean glass$isSelf();
    void glass$setSelf(boolean self);
}
