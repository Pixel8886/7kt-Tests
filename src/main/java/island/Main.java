package island;

import island.config.Config;
import island.engine.Simulation;
import island.ui.IslandApp;


public class Main {

    public static void main(String[] args) {
        Simulation simulation = new Simulation();
        if (Config.SHOW_GUI) {
            IslandApp.launchApp(simulation, args);
        } else {
            simulation.start();
            simulation.awaitFinish();
        }
    }
}
