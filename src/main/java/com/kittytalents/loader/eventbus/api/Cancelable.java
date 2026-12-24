package com.kittytalents.loader.eventbus.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

/** Marks an {@link Event} whose poster looks at {@link Event#isCanceled()}. */
@Target(ElementType.TYPE)
public @interface Cancelable {
}
