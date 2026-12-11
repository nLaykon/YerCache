package uk.laykon.yercache.autoreg;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

//!Used to define the "template" of each tab complete
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface JTabComplete {
    String[] value();
}