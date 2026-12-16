package com.glass.client.event.events;

import com.glass.client.event.Event;

public class KeyEvent extends Event {
    public final int key, action, modifiers;
    public KeyEvent(int key, int action, int modifiers) { this.key = key; this.action = action; this.modifiers = modifiers; }
}
