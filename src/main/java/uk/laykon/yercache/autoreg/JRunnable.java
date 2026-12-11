package uk.laykon.yercache.autoreg;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

//! Used to define the "template" of each runnable
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface JRunnable {
    long delayTicks() default 0L;
    long periodTicks() default 20L;
    boolean async() default false;
}
