package com.auca.interfaces;

/** Anything that can be found by an identifier and may be active or inactive. */
public interface Identifiable {
    String getId();

    String getDisplayName();

    boolean isActive();
}
