package uk.laykon.yercache.runnables;

import uk.laykon.yercache.autoreg.JRunnable;

public class ExampleRunnable {
    @JRunnable(delayTicks = 0, periodTicks = 100, async = false)
    public void run(){
        System.out.println("Hello World!");
    }
}
