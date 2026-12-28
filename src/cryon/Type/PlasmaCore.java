package cryon.Type;

import arc.math.Mathf;
import arc.util.io.Reads;
import arc.util.io.Writes;

/** D-T plasma, separate from LiquidModule. Temperatures are gameplay keV, time is seconds. */
public class PlasmaCore {
    public static final float capacity = 20f;
    public float deuterium, tritium, helium, temperature, density, confinementTime;
    public float current, magneticField, fusionPower, wallHeat;
    public boolean quenched;

    public float amount(){ return deuterium + tritium + helium; }
    public float energy(){ return amount() * temperature; }
    public float ashFraction(){ return amount() > 0f ? helium / amount() : 0f; }
    public float lawson(){ return density * temperature * confinementTime; }
    public void refresh(){ density = (deuterium + tritium) / capacity; }

    public float inject(boolean isDeuterium, float requested){
        float added = Math.min(Math.max(0f, requested), Math.max(0f, capacity - amount()));
        float energy = energy();
        if(isDeuterium) deuterium += added; else tritium += added;
        // Cold injected gas dilutes the plasma and requires external heating.
        temperature = amount() > 0f ? (energy + added * 0.05f) / amount() : 0f;
        refresh();
        return added;
    }

    public void addEnergy(float energy){
        if(amount() > 0.0001f) temperature += Math.max(0f, energy) / amount();
    }

    public static float reactivity(float temperature){
        if(temperature < 1f) return 0f;
        float theta = temperature / 15f;
        return theta * theta * (float)Math.exp(2f * (1f - theta));
    }

    public static float power(float temperature, float density, float tau, float mix, float ash){
        return 240f * density * density * Mathf.clamp(mix) * reactivity(temperature)
                * tau / (tau + 1f) * (1f - Mathf.clamp(ash)) * (1f - Mathf.clamp(ash));
    }

    public void advance(float seconds, boolean closed, float tf, float pf, float cs){
        if(!Float.isFinite(seconds) || seconds <= 0f) return;
        // Simple game recipe: a closed loop burns equal amounts of both fuels.
        // Temperature and magnetic values are visual indicators, not ignition gates.
        helium = 0f;
        quenched = false;
        fusionPower = 0f;
        boolean running = closed && deuterium > 0f && tritium > 0f;
        if(running){
            float burned = Math.min(Math.min(deuterium, tritium), 0.04f * seconds);
            deuterium -= burned;
            tritium -= burned;
            fusionPower = burned * 6000f / seconds;
        }
        current = running ? 1f : 0f;
        magneticField = running ? 1f : 0f;
        confinementTime = running ? 10f : 0f;
        temperature = running ? 15f : Math.max(0f, temperature - seconds * 5f);
        // Bounded game heat reservoir; no runaway, leakage, ash or quench simulation.
        wallHeat = Mathf.clamp(wallHeat + (fusionPower * 0.8f - 20f) * seconds, 0f, 1000f);
        refresh();
    }

    public void write(Writes write){
        write.f(deuterium); write.f(tritium); write.f(helium); write.f(temperature);
        write.f(current); write.f(wallHeat);
    }

    private static float safe(float value, float max){
        return Float.isFinite(value) ? Mathf.clamp(value, 0f, max) : 0f;
    }

    public void read(Reads read){
        deuterium = safe(read.f(), capacity); tritium = safe(read.f(), capacity); helium = safe(read.f(), capacity);
        float scale = Math.min(1f, capacity / Math.max(0.0001f, amount()));
        deuterium *= scale; tritium *= scale; helium *= scale;
        temperature = safe(read.f(), 100f); current = safe(read.f(), 1f); wallHeat = safe(read.f(), 10000f);
        refresh();
    }
}
