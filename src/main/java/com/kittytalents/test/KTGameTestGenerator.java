package com.kittytalents.test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A public static method returning {@code Collection<KTGameTests.Generated>}: one game test per element (the 1.20.1
 * {@code @GameTestGenerator}). Called once, when test functions are registered.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface KTGameTestGenerator {
}
