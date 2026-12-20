package com.kittytalents.test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A Kitty Talents game test. Same fields as the 1.20.1 {@code @GameTest}, so the tests read the same on every version.
 *
 * <p>26.x game tests are data-driven (a test function plus a test instance in a datapack). {@link KTGameTests} turns
 * every method with this annotation into both; the loader glue registers them only on a game test server.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface KTGameTest {
    /** Structure: "empty" or "arena" (kittytalents namespace), or a full id. */
    String template() default "empty";

    int timeoutTicks() default 100;

    /** Tests with a batch run in their own test environment, apart from all other tests. */
    String batch() default "";

    int setupTicks() default 0;

    boolean required() default true;

    int attempts() default 1;

    int requiredSuccesses() default 1;
}
