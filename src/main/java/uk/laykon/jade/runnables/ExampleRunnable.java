package uk.laykon.jade.runnables;

import uk.laykon.jade.autoreg.JRunnable;

public class ExampleRunnable {
    @JRunnable(delayTicks = 0, periodTicks = 100, async = false)
    public void run(){
        System.out.println("Hello World!");
    }
}
