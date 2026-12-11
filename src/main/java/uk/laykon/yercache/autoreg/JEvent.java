package uk.laykon.yercache.autoreg;

import org.bukkit.event.EventPriority;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

//!Used to define the "template" of each event
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface JEvent {
    EventPriority priority() default EventPriority.NORMAL;
    boolean ignoreCancelled() default false;
}
